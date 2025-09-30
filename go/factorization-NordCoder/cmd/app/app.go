package main

import (
	"factorization/internal/fact"
	"fmt"
	"log"
	"os"
)

func main() {
	slice := []int{-1}
	done := make(chan struct{})
	if err := fact.New().Do(done, slice, os.Stdout, fact.Config{
		FactorizationWorkers: 1,
		WriteWorkers:         1,
	}); err != nil {
		log.Fatal(err)
	}

	fmt.Println("Finished")
}
