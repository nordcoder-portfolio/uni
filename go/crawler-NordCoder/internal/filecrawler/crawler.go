package crawler

import (
	"context"
	"crawler/internal/fs"
	"crawler/internal/workerpool"
	"encoding/json"
	"sync"
)

// Configuration holds the configuration for the crawler, specifying the number of workers for
// file searching, processing, and accumulating tasks. The values for SearchWorkers, FileWorkers,
// and AccumulatorWorkers are critical to efficient performance and must be defined in
// every configuration.
type Configuration struct {
	SearchWorkers      int // Number of workers responsible for searching files.
	FileWorkers        int // Number of workers for processing individual files.
	AccumulatorWorkers int // Number of workers for accumulating results.
}

// Combiner is a function type that defines how to combine two values of type R into a single
// result. Combiner is not required to be thread-safe
//
// Combiner can either:
//   - Modify one of its input arguments to include the result of the other and return it,
//     or
//   - Create a new combined result based on the inputs and return it.
//
// It is assumed that type R has a neutral element (forming a monoid)
type Combiner[R any] func(current R, accum R) R

// Crawler represents a concurrent crawler implementing a map-reduce model with multiple workers
// to manage file processing, transformation, and accumulation tasks. The crawler is designed to
// handle large sets of files efficiently, assuming that all files can fit into memory
// simultaneously.
type Crawler[T, R any] interface {
	// Collect performs the full crawling operation, coordinating with the file system
	// and worker pool to process files and accumulate results. The result type R is assumed
	// to be a monoid, meaning there exists a neutral element for combination, and that
	// R supports an associative combiner operation.
	// The result of this collection process, after all reductions, is returned as type R.
	//
	// Important requirements:
	// 1. Number of workers in the Configuration is mandatory for managing workload efficiently.
	// 2. FileSystem and Accumulator must be thread-safe.
	// 3. Combiner does not need to be thread-safe.
	// 4. If an accumulator or combiner function modifies one of its arguments,
	//    it should return that modified value rather than creating a new one,
	//    or alternatively, it can create and return a new combined result.
	// 5. Context cancellation is respected across workers.
	// 6. Type T is derived by json-deserializing the file contents, and any issues in deserialization
	//    must be handled within the worker.
	// 7. The combiner function will wait for all workers to complete, ensuring no goroutine leaks
	//    occur during the process.
	Collect(
		ctx context.Context,
		fileSystem fs.FileSystem,
		root string,
		conf Configuration,
		accumulator workerpool.Accumulator[T, R],
		combiner Combiner[R],
	) (R, error)
}

type crawlerImpl[T, R any] struct{}

func New[T, R any]() *crawlerImpl[T, R] {
	return &crawlerImpl[T, R]{}
}

func (c *crawlerImpl[T, R]) Collect(
	ctx context.Context,
	fileSystem fs.FileSystem,
	root string,
	conf Configuration,
	accumulator workerpool.Accumulator[T, R],
	combiner Combiner[R],
) (R, error) {
	files := make(chan string) // channel with filepaths, used by transformer

	var funcError error
	errorLock := &sync.Mutex{}

	setError := func(err error) { // function to safely set error
		errorLock.Lock() // locking to avoid data race
		defer errorLock.Unlock()
		if funcError == nil {
			funcError = err
		}
	}

	getError := func() error { // function to safely get error without races
		errorLock.Lock() // locking to avoid data race
		defer errorLock.Unlock()
		return funcError
	}

	deserializingPool := workerpool.New[string, T]() // starting deserializing routines that transform string path to a file contains
	deserializedElements := deserializingPool.Transform(ctx, conf.FileWorkers, files, func(current string) T {
		defer func() { // func to recover from panic
			if err := recover(); err != nil {
				setError(err.(error))
			}
		}()

		file, err := fileSystem.Open(current) // open file
		if err != nil {                       // check if no err
			setError(err)
			var elem T
			return elem
		}

		buf := make([]byte, 64)  // buffer for file contains (64 cause max is 11)
		n, err := file.Read(buf) // read bytes from file

		if err != nil {
			setError(err)
			var elem T
			return elem
		}

		file.Close()

		var result T
		err = json.Unmarshal(buf[:n], &result) // deserialize bytes to T

		if err != nil {
			setError(err)
			var elem T
			return elem
		}
		return result
	})

	accumulationPool := workerpool.New[T, R]() // starting accumulation workers that accumulate the result of strings from transformed paths
	accumulatedResults := accumulationPool.Accumulate(ctx, conf.AccumulatorWorkers, deserializedElements, accumulator)

	combinationWg := sync.WaitGroup{} // waitgroup for combinating
	combinationWg.Add(1)
	var combinedResult R // starting combiner
	go func() {
		defer combinationWg.Done()
		for {
			select {
			case <-ctx.Done():
				return
			case v, ok := <-accumulatedResults: // get intermediate accumulation
				if !ok {
					return
				}
				combinedResult = combiner(v, combinedResult)
			}
		}
	}()

	searchingPool := workerpool.New[string, R]()
	searchingPool.List(ctx, conf.SearchWorkers, root, func(parent string) []string { // searching for files
		defer func() { // func to recover from panic
			if err := recover(); err != nil {
				setError(err.(error))
			}
		}()

		entries, err := fileSystem.ReadDir(parent) // get filenames from directory
		if err != nil {
			setError(err) // using special safe function to set the error
			return nil
		}

		var result []string
		if getError() != nil { // using special safe function to get the error
			return result // if panic occurs, return empty lists to stop execution faster
		}

		for _, entry := range entries { // loop through directory contains, handle
			if entry.IsDir() {
				result = append(result, fileSystem.Join(parent, entry.Name()))
			} else {
				select {
				case <-ctx.Done():
					return result
				case files <- fileSystem.Join(parent, entry.Name()): // put full path to files channel
				}
			}
		}
		return result
	})

	close(files) // close files channel after all dirs done

	combinationWg.Wait() // what til all files

	select {
	case <-ctx.Done():
		return combinedResult, ctx.Err() // if done closed, return ctx.Err()
	default:
		return combinedResult, getError() // else return base
	}
}
