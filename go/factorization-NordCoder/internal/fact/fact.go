package fact

import (
	"errors"
	"fmt"
	"io"
	"math"
	"runtime"
	"strconv"
	"strings"
	"sync"
)

var (
	// ErrFactorizationCancelled is returned when the factorization process is cancelled via the done channel.
	ErrFactorizationCancelled = errors.New("cancelled")

	// ErrWriterInteraction is returned if an error occurs while interacting with the writer
	// triggering early termination.
	ErrWriterInteraction = errors.New("writer interaction")

	ErrConfigInvalid = errors.New("invalid config")
)

// Config defines the configuration for factorization and write workers.
type Config struct {
	FactorizationWorkers int
	WriteWorkers         int
}

type workerSuitcase struct {
	done              <-chan struct{}
	ownDone           chan struct{}
	err               *error
	sendErrorAndClose *sync.Once
	factorsCh         chan []string
	wg                *sync.WaitGroup
}

// Factorization interface represents a concurrent prime factorization task with configurable workers.
// Thread safety and error handling are implemented as follows:
// - The provided writer must be thread-safe to handle concurrent writes from multiple workers.
// - Output uses '\n' for newlines.
// - Factorization has a time complexity of O(sqrt(n)) per number.
// - If an error occurs while writing to the writer, early termination is triggered across all workers.
type Factorization interface {
	// Do performs factorization on a list of integers, writing the results to an io.Writer.
	// - done: a channel to signal early termination.
	// - numbers: the list of integers to factorize.
	// - writer: the io.Writer where factorization results are output.
	// - config: optional worker configuration.
	// Returns an error if the process is cancelled or if a writer error occurs.
	Do(done <-chan struct{}, numbers []int, writer io.Writer, config ...Config) error
}

// factorizationImpl provides an implementation for the Factorization interface.
type factorizationImpl struct{}

func New() *factorizationImpl {
	return &factorizationImpl{}
}

func (f *factorizationImpl) Do(
	done <-chan struct{},
	numbers []int,
	writer io.Writer,
	config ...Config,
) error {

	if !validateConfig(&config) {
		return ErrConfigInvalid
	}

	factorsCh := make(chan []string, len(numbers)) // channel for factorization results (to write)
	numbersCh := make(chan int, len(numbers))      // channel for given numbers
	var err error                                  // for errors
	var wg sync.WaitGroup
	var factorizationWg sync.WaitGroup
	var sendErrorAndClose sync.Once
	ownDone := make(chan struct{}) // done channel to end all functions if error occurs

	workerVars := &workerSuitcase{
		done, ownDone, &err, &sendErrorAndClose, factorsCh, &wg,
	}

	wg.Add(1)
	go func() { // NOTE: discussed in tg
		defer wg.Done()

		for _, number := range numbers { // fill num channel with numbers
			select {
			case <-done:
				sendErrorAndClose.Do(func() {
					err = ErrFactorizationCancelled
					close(ownDone)
				})
				return
			case <-ownDone:
				return
			case numbersCh <- number:
			}
		}
		close(numbersCh) // close it cause there's not going to be any insertions
	}()

	for i := 0; i < config[0].FactorizationWorkers; i++ { // run factorization workers
		factorizationWg.Add(1)
		go factorizationWorker(workerVars, numbersCh, &factorizationWg)
	}

	for i := 0; i < config[0].WriteWorkers; i++ { // run write workers
		wg.Add(1)
		go writeWorker(workerVars, writer)
	}

	factorizationWg.Wait()
	close(factorsCh) // factorsCh closes when all nums are factorized (writers then know when to stop execution)

	wg.Wait()

	return err
}

func factorize(n int) []int {
	var factors []int

	if n == 1 || n == -1 || n == 0 {
		return append(factors, n)
	}
	if n < 0 {
		factors = append(factors, -1)
	}

	for n%2 == 0 {
		factors = append(factors, 2)
		n /= 2
	}

	limit := int(math.Sqrt(math.Abs(float64(n))))
	for i := 3; i <= limit; i += 2 {
		for n%i == 0 {
			factors = append(factors, i)
			n /= i
		}
	}

	if n > 2 || n < -2 {
		if n < 0 {
			n *= -1
		}
		factors = append(factors, n)
	}
	return factors
}

func validateConfig(config *[]Config) bool {
	if len(*config) == 0 {
		*config = append(*config, Config{runtime.GOMAXPROCS(0) / 2, runtime.GOMAXPROCS(0) / 2})
		return true
	}
	return (*config)[0].WriteWorkers > 0 && (*config)[0].FactorizationWorkers > 0
}

func toString(nums []int, num int) []string { // function between factorization and write
	var res []string
	res = append(res, strconv.Itoa(num)+" = ") // ex. (15 = )....

	for i := 0; i < len(nums); i++ {
		if i > 0 {
			res = append(res, " * ")
		}
		res = append(res, strconv.Itoa(nums[i]))
	}

	return append(res, "\n")
}

func factorizationWorker(workerVars *workerSuitcase, numbers chan int, factWg *sync.WaitGroup) {
	defer factWg.Done()
	for {
		select {
		case <-workerVars.done: // outer done to finish everything
			workerVars.sendErrorAndClose.Do(func() {
				*(workerVars.err) = ErrFactorizationCancelled
				close(workerVars.ownDone)
			})
			return
		case <-workerVars.ownDone:
			return
		case num, ok := <-numbers: // if there are numbers in num channel, factorize it, else stop execution
			if !ok {
				return
			}
			select {
			case <-workerVars.done:
				workerVars.sendErrorAndClose.Do(func() {
					*(workerVars.err) = ErrFactorizationCancelled
					close(workerVars.ownDone)
				})
				return
			case <-workerVars.ownDone:
				return
			case workerVars.factorsCh <- toString(factorize(num), num): // put its stringed factors in "toWrite" channel
			}
		}
	}
}

func writeWorker(workerVars *workerSuitcase, writer io.Writer) {
	defer workerVars.wg.Done()
	for {
		select {
		case <-workerVars.done: // outer done to finish everything
			workerVars.sendErrorAndClose.Do(func() {
				*(workerVars.err) = ErrFactorizationCancelled
				close(workerVars.ownDone)
			})
			return
		case <-workerVars.ownDone:
			return
		case result, ok := <-workerVars.factorsCh: // if there's anything to write, write, else stop execution
			if !ok {
				return
			}
			if _, writerErr := writer.Write([]byte(strings.Join(result, ""))); writerErr != nil {
				workerVars.sendErrorAndClose.Do(func() {
					*(workerVars.err) = fmt.Errorf("%w %w", ErrWriterInteraction, writerErr)
					close(workerVars.ownDone)
				})
				return
			}
		}
	}
}
