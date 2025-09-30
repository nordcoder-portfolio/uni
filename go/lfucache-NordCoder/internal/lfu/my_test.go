package lfu

import (
	"fmt"
	"github.com/stretchr/testify/assert"
	"testing"
)

func TestCapacity(t *testing.T) {
	cache := New[int, int](100)

	assert.Equal(t, 100, cache.Capacity())

	cache = New[int, int]()

	assert.Equal(t, DefaultCapacity, cache.Capacity())
}

func TestSimple(t *testing.T) {
	cache := New[int, int](5)

	cache.Put(1, 1)
	cache.Put(2, 2)
	cache.Put(3, 3)
	cache.Put(4, 4)
	cache.Put(5, 5)

	cache.Get(1)
	cache.Get(1)
	cache.Get(2)

	//cache.existingFrequencies.PrintAll()
}

func TestFreqUpdate(t *testing.T) {
	cache := New[int, int](3)

	cache.Put(1, 1)
	cache.Put(2, 2)
	cache.Put(3, 3)
	cache.Put(3, 3)
	cache.Put(2, 2)
	cache.Put(1, 1)

	keys, values := collect(cache.All())

	fmt.Print(keys)
	fmt.Print(values)
}
