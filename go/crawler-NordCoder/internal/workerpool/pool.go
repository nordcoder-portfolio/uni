package workerpool

import (
	"context"
	"sync"
)

// Accumulator is a function type used to aggregate values of type T into a result of type R.
// It must be thread-safe, as multiple goroutines will access the accumulator function concurrently.
// Each worker will produce intermediate results, which are combined with an initial or
// accumulated value.
type Accumulator[T, R any] func(current T, accum R) R

// Transformer is a function type used to transform an element of type T to another type R.
// The function is invoked concurrently by multiple workers, and therefore must be thread-safe
// to ensure data integrity when accessed across multiple goroutines.
// Each worker independently applies the transformer to its own subset of data, and although
// no shared state is expected, the transformer must handle any internal state in a thread-safe
// manner if present.
type Transformer[T, R any] func(current T) R

// Searcher is a function type for exploring data in a hierarchical manner.
// Each call to Searcher takes a parent element of type T and returns a slice of T representing
// its child elements. Since multiple goroutines may call Searcher concurrently, it must be
// thread-safe to ensure consistent results during recursive  exploration.
//
// Important considerations:
//  1. Searcher should be designed to avoid race conditions, particularly if it captures external
//     variables in closures.
//  2. The calling function must handle any state or values in closures, ensuring that
//     captured variables remain consistent throughout recursive or hierarchical search paths.
type Searcher[T any] func(parent T) []T

// Pool is the primary interface for managing worker pools, with support for three main
// operations: Transform, Accumulate, and List. Each operation takes an input channel, applies
// a transformation, accumulation, or list expansion, and returns the respective output.
type Pool[T, R any] interface {
	// Transform applies a transformer function to each item received from the input channel,
	// with results sent to the output channel. Transform operates concurrently, utilizing the
	// specified number of workers. The number of workers must be explicitly defined in the
	// configuration for this function to handle expected workloads effectively.
	// Since multiple workers may call the transformer function concurrently, it must be
	// thread-safe to prevent race conditions or unexpected results when handling shared or
	// internal state. Each worker independently applies the transformer function to its own
	// data subset.
	Transform(ctx context.Context, workers int, input <-chan T, transformer Transformer[T, R]) <-chan R

	// Accumulate applies an accumulator function to the items received from the input channel,
	// with results accumulated and sent to the output channel. The accumulator function must
	// be thread-safe, as multiple workers concurrently update the accumulated result.
	// The output channel will contain intermediate accumulated results as R
	Accumulate(ctx context.Context, workers int, input <-chan T, accumulator Accumulator[T, R]) <-chan R

	// List expands elements based on a searcher function, starting
	// from the given element. The searcher function finds child elements for each parent,
	// allowing exploration in a tree-like structure.
	// The number of workers should be configured based on the workload, ensuring each worker
	// independently processes assigned elements.
	List(ctx context.Context, workers int, start T, searcher Searcher[T])
}

type poolImpl[T, R any] struct{}

func New[T, R any]() *poolImpl[T, R] {
	return &poolImpl[T, R]{}
}

func (p *poolImpl[T, R]) Accumulate( // accumulator function
	ctx context.Context,
	workers int,
	input <-chan T,
	accumulator Accumulator[T, R],
) <-chan R {
	res := make(chan R) // channel where we put intermediate results

	wg := &sync.WaitGroup{}

	for i := 0; i < workers; i++ {
		wg.Add(1)
		go func() {
			defer wg.Done()
			var localResult R
			for {
				select {
				case <-ctx.Done(): // if outer done then exit
					return
				case v, ok := <-input:
					if !ok {
						select {
						case <-ctx.Done(): // if outer done then exit
							return
						case res <- localResult:
						}
						return
					}

					localResult = accumulator(v, localResult)

				}
			}
		}()
	}

	go func() {
		defer close(res)
		wg.Wait()
	}()

	return res
}

func (p *poolImpl[T, R]) List(ctx context.Context, workers int, start T, searcher Searcher[T]) {
	wg := &sync.WaitGroup{}

	currentLayer := []T{start}  // put only a start vertex to the first layer (tree-like structure)
	for len(currentLayer) > 0 { // forall layers
		nodes := generator(ctx, currentLayer) // channel with input elements

		var nextLayer []T            // next layer of elements
		var nextLayerLock sync.Mutex // mutex to lock nextLayer for use of many workers

		factWorkers := workers // given workers first

		if len(currentLayer) < workers {
			factWorkers = len(currentLayer) // if number of elements is less than given worker number, no need to create more
		}

		for i := 0; i < factWorkers; i++ {
			wg.Add(1)
			go func() {
				defer wg.Done() // if outer done then exit

				for {
					select {
					case <-ctx.Done(): // if outer done then exit
						return
					case node, ok := <-nodes:
						if !ok { // if input closed and its ran out of elements exit
							return
						}
						children := searcher(node) // use given searcher function

						nextLayerLock.Lock()                       // lock to put elements to nextLayer slice
						nextLayer = append(nextLayer, children...) // put elements in result
						nextLayerLock.Unlock()                     // unlock to continue

					}
				}
			}()
		}
		wg.Wait()
		currentLayer = nextLayer
	}
}

func generator[T any](ctx context.Context, elements []T) <-chan T { // function to continuously
	ch := make(chan T) // result channel

	go func() {
		defer close(ch)
		for _, element := range elements {
			select { // wait til the end
			case <-ctx.Done(): // if outer done then exit
				return
			case ch <- element: // put element to channel
			}
		}
	}()

	return ch
}

func (p *poolImpl[T, R]) Transform(
	ctx context.Context,
	workers int,
	input <-chan T,
	transformer Transformer[T, R],
) <-chan R {
	res := make(chan R) // channel for transformed elements

	wg := &sync.WaitGroup{} // wait group to know where all workers done
	for i := 0; i < workers; i++ {
		wg.Add(1) // add wg for each worker
		go func() {
			defer wg.Done() // subtract from wg when routine exiting
			for {
				select {
				case <-ctx.Done(): // if outer done then exit
					return
				case v, ok := <-input:
					if !ok { // if input closed and its ran out of elements exit
						return
					}
					select {
					case <-ctx.Done(): // if outer done then exit
						return
					case res <- transformer(v): // use given tarnsformer function
					}
				}
			}
		}()
	}

	go func() { // routine to close result, when all workers are done
		defer close(res) // close result
		wg.Wait()        // when all workers are done
	}()

	return res // return res before workers done
}
