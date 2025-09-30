package lfu

import (
	"errors"
	"iter"
	"lfucache/internal/linkedlist"
)

var ErrKeyNotFound = errors.New("key not found")

const DefaultCapacity = 5

// Cache
// O(capacity) memory
type Cache[K comparable, V any] interface {
	// Get returns the value of the key if the key exists in the cache,
	// otherwise, returns ErrKeyNotFound.
	//
	// O(1)
	Get(key K) (V, error)

	// Put updates the value of the key if present, or inserts the key if not already present.
	//
	// When the cache reaches its capacity, it should invalidate and remove the least frequently used key
	// before inserting a new item. For this problem, when there is a tie
	// (i.e., two or more keys with the same frequency), the least recently used key would be invalidated.
	//
	// O(1)
	Put(key K, value V)

	// All returns the iterator in descending order of frequency.
	// If two or more keys have the same frequency, the most recently used key will be listed first.
	//
	// O(capacity)
	All() iter.Seq2[K, V]

	// Size returns the cache size.
	//
	// O(1)
	Size() int

	// Capacity returns the cache capacity.
	//
	// O(1)
	Capacity() int

	// GetKeyFrequency returns the element's frequency if the key exists in the cache,
	// otherwise, returns ErrKeyNotFound.
	//
	// O(1)
	GetKeyFrequency(key K) (int, error)
}

/*
	general idea:
		there are two maps, linked list, and minValue
		first map contains frequency as a key and a list of elements (key-value pairs) with this frequency
		linked list only has existing frequencies maintained on sorted order
		second map contains cache key as a key and a struct of according
		(frequency, pointer on its freq in frequency list, pointer on its element in elementList)

		Put: we add an element(key-value) list of first map, maintain freqList and minvalue, add according items in third map,
		if capacity reached, use minValue to remove least frequently used element

		Get: we remove an element(key-value) from its first map list and put it into the Next, maintain freqList and minvalue, replacing
		struct in second map

		All: freqList is sorted, each list in first map is sorted, so we iterate through first map with freqList

		ps it's quite hard to write readable code implementing A&DS (tips?)
*/

type freqNPointers[V any] struct {
	freq         int
	valListNode  *linkedlist.CustomListNode[V]
	freqListNode *linkedlist.CustomListNode[int]
}

// only needed to implement iter.Seq2
// because we need key-value pairs, iterating through values
// it's one of the ways to get value's key
type keyValuePair[K comparable, V any] struct {
	key   K
	value V
}

// newFreqNodeStruct returns new struct with frequency, pointer on freqList node
// and a pointer on value list node
func newFreqNodeStruct[V any](freq int, valListPointer *linkedlist.CustomListNode[V], freqListPointer *linkedlist.CustomListNode[int]) *freqNPointers[V] {
	return &freqNPointers[V]{freq, valListPointer, freqListPointer}
}

// newKeyToValuePair returns a pair of given key & value
func newKeyToValuePair[K comparable, V any](key K, value V) *keyValuePair[K, V] {
	return &keyValuePair[K, V]{key, value}
}

// cacheImpl represents LFU cache
type cacheImpl[K comparable, V any] struct {
	capacity            int
	size                int
	minFreq             int
	existingFrequencies linkedlist.CustomList[int]
	keyToFreqNPointers  map[K]*freqNPointers[*keyValuePair[K, V]]
	freqToValList       map[int]linkedlist.CustomList[*keyValuePair[K, V]] // interface's already pointer-like, so without *
}

// New initializes the cache with the given capacity.
// If no capacity is provided, the cache will use DefaultCapacity.
func New[K comparable, V any](capacity ...int) *cacheImpl[K, V] {
	var cacheCapacity int
	if len(capacity) > 0 {
		if capacity[0] < 0 {
			panic("cache must have non-negative capacity")
		}
		cacheCapacity = capacity[0]
	} else {
		cacheCapacity = DefaultCapacity
	}

	return &cacheImpl[K, V]{
		capacity:            cacheCapacity,                                                           // default capacity if no capacity provided
		size:                0,                                                                       // obvious
		minFreq:             0,                                                                       // (in fact does not exist but doesn't break anything)
		existingFrequencies: linkedlist.NewCustomList[int](),                                         // list for sorted frequencies
		keyToFreqNPointers:  make(map[K]*freqNPointers[*keyValuePair[K, V]], cacheCapacity),          // map to store pointers and frequency corresponding to a key2
		freqToValList:       make(map[int]linkedlist.CustomList[*keyValuePair[K, V]], cacheCapacity), // map to store lists of values with freq as a key
	}
}

func (l *cacheImpl[K, V]) Get(key K) (V, error) {
	pair, ok := l.keyToFreqNPointers[key]
	if !ok {
		var zeroVal V
		return zeroVal, ErrKeyNotFound // no key ;((
	}
	if pair.freq == l.minFreq && l.getNFreqList(l.minFreq).Size() == 1 { // if getting last element of minFreq
		l.minFreq += 1 // inc it
	}

	nextExistingFrequenciesNode := l.getNextFrequencyNode(pair.freqListNode, pair.freq)

	if l.getNFreqList(pair.freq).Size() == 1 { // if was last element of this frequency
		l.existingFrequencies.RemoveNode(pair.freqListNode) // remove the frequency from frequency list
	}

	l.getNFreqList(pair.freq).RemoveNode(pair.valListNode) // removing node from nth frequency list
	l.deleteIfNFreqListEmpty(pair.freq)                    // if it was the last element, delete the list

	l.putPairByFreq(pair.valListNode.Val, nextExistingFrequenciesNode, pair.freq+1)
	return l.keyToFreqNPointers[key].valListNode.Val.value, nil
}

// (clearing)
// returns pointer on curFreq+1 node in frequency list (creates it if needed)
func (l *cacheImpl[K, V]) getNextFrequencyNode(curNode *linkedlist.CustomListNode[int], curFreq int) *linkedlist.CustomListNode[int] {
	nextExistingFrequenciesNode := curNode.Next
	if nextExistingFrequenciesNode != nil {
		if nextExistingFrequenciesNode.Val != curFreq+1 {
			nextExistingFrequenciesNode = l.existingFrequencies.InsertAfter(curNode, curFreq+1)
		}
	} else {
		l.existingFrequencies.Append(curFreq + 1)
		nextExistingFrequenciesNode = l.existingFrequencies.GetLastElementNode()
	}
	return nextExistingFrequenciesNode
}

// (clearing)
// fills maps with (key, value) pair
func (l *cacheImpl[K, V]) putPairByFreq(pair *keyValuePair[K, V], frequenciesNode *linkedlist.CustomListNode[int], freq int) {
	l.createNFreqListIfNil(freq)

	l.getNFreqList(freq).Append(pair)
	l.keyToFreqNPointers[pair.key] = newFreqNodeStruct(freq, l.getNFreqList(freq).GetLastElementNode(), frequenciesNode)
}

func (l *cacheImpl[K, V]) Put(key K, value V) {
	if _, ok := l.keyToFreqNPointers[key]; ok {
		l.updateExistingKey(key, value)
		return
	}

	l.evictIfCapacityReached()
	l.insertNewKey(key, value)
}

// updateExistingKey updates existing key
// (in case you put nth value with the same key)
func (l *cacheImpl[K, V]) updateExistingKey(key K, value V) {
	_, _ = l.Get(key)
	l.keyToFreqNPointers[key].valListNode.Val.value = value
}

// seems like 40% is a bit too much...
func (l *cacheImpl[K, V]) evictIfCapacityReached() {
	if l.Size() == l.Capacity() {
		if l.minimalFreqList().Size() == 1 {
			l.existingFrequencies.RemoveFirst()
		}
		delete(l.keyToFreqNPointers, l.minimalFreqList().GetFirst().key)
		l.minimalFreqList().RemoveFirst()
		l.deleteIfNFreqListEmpty(l.minFreq)
		l.size--
	}
}

// insertNewKey inserts new key
func (l *cacheImpl[K, V]) insertNewKey(key K, value V) {
	if l.existingFrequencies.Size() == 0 || l.existingFrequencies.GetFirst() != 1 {
		l.existingFrequencies.InsertFirst(1)
	}
	existingFrequenciesNode := l.existingFrequencies.GetFirstElementNode()

	l.putNewValue(key, value, existingFrequenciesNode)
}

// putNewValue puts new value I think
func (l *cacheImpl[K, V]) putNewValue(key K, value V, frequenciesNode *linkedlist.CustomListNode[int]) {
	l.putPairByFreq(newKeyToValuePair(key, value), frequenciesNode, 1)
	l.minFreq = 1
	l.size++
}

func (l *cacheImpl[K, V]) getNFreqList(n int) linkedlist.CustomList[*keyValuePair[K, V]] {
	return l.freqToValList[n]
}

func (l *cacheImpl[K, V]) minimalFreqList() linkedlist.CustomList[*keyValuePair[K, V]] {
	return l.freqToValList[l.minFreq]
}

func (l *cacheImpl[K, V]) deleteIfNFreqListEmpty(n int) {
	if l.getNFreqList(n).Size() == 0 {
		delete(l.freqToValList, n)
	}
}

// (clearing)
// createNFreqListIfNil creates new list with
func (l *cacheImpl[K, V]) createNFreqListIfNil(n int) {
	if l.freqToValList[n] == nil {
		l.freqToValList[n] = linkedlist.NewCustomList[*keyValuePair[K, V]]()
	}
}

func (l *cacheImpl[K, V]) All() iter.Seq2[K, V] {
	return func(yield func(K, V) bool) {
		for freq := range l.existingFrequencies.AllReversed() {
			for kv := range l.freqToValList[freq].AllReversed() {
				if !yield(kv.key, kv.value) {
					return
				}
			}
		}
	}
}

// Size returns current cache size
func (l *cacheImpl[K, V]) Size() int {
	return l.size
}

// Capacity returns cache capacity
func (l *cacheImpl[K, V]) Capacity() int {
	return l.capacity
}

// GetKeyFrequency returns frequency according to this key
func (l *cacheImpl[K, V]) GetKeyFrequency(key K) (int, error) {
	if pair, ok := l.keyToFreqNPointers[key]; !ok {
		return 0, ErrKeyNotFound
	} else {
		return pair.freq, nil
	}
}
