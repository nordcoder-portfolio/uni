package lfu

import (
	"github.com/stretchr/testify/assert"
	"lfucache/internal/linkedlist"
	"testing"
)

func fillListWithIntegers(list linkedlist.CustomList[int], upb int) {
	for i := 0; i < upb; i++ {
		list.Append(i)
	}
}

// Append
func TestAppendSingle(t *testing.T) {
	list := linkedlist.NewCustomList[int]()

	list.Append(5)

	assert.Equal(t, 5, list.GetFirst())
	assert.Equal(t, 1, list.Size())
}

func TestAppendMultiple(t *testing.T) {
	list := linkedlist.NewCustomList[int]()

	fillListWithIntegers(list, 5)

	assert.Equal(t, 4, list.GetLastElementNode().Val)
	assert.Equal(t, 5, list.Size())
}

// InsertFirst
func TestInsertFirstSingle(t *testing.T) {
	list := linkedlist.NewCustomList[int]()

	list.InsertFirst(5)

	assert.Equal(t, 5, list.GetFirst())
	assert.Equal(t, 1, list.Size())
}

func TestInsertFirstMultiple(t *testing.T) {
	list := linkedlist.NewCustomList[int]()

	for i := 0; i < 5; i++ {
		list.InsertFirst(i)
	}

	assert.Equal(t, 4, list.GetFirst())
	assert.Equal(t, 0, list.GetLastElementNode().Val)
	assert.Equal(t, 5, list.Size())
}

// InsertAfter
func TestInsertAfterLast(t *testing.T) {
	list := linkedlist.NewCustomList[int]()

	fillListWithIntegers(list, 5)

	node := list.GetLastElementNode()

	list.InsertAfter(node, 5)

	assert.Equal(t, 5, list.GetLastElementNode().Val)
	assert.Equal(t, 6, list.Size())
}

func TestInsertAfterBetween(t *testing.T) {
	list := linkedlist.NewCustomList[int]()

	fillListWithIntegers(list, 5)

	node := list.GetLastElementNode()

	fillListWithIntegers(list, 5)

	list.InsertAfter(node, 100)

	assert.Equal(t, 100, list.Get(5))
	assert.Equal(t, 11, list.Size())
	assert.Equal(t, 100, node.Next.Val)
	assert.Equal(t, 3, node.Prev.Val)
}

func TestInsertAfterMultiple(t *testing.T) {
	list := linkedlist.NewCustomList[int]()

	fillListWithIntegers(list, 5)

	node := list.GetLastElementNode()

	for i := 5; i < 10; i++ {
		list.InsertAfter(node, i)
	}

	assert.Equal(t, 10, list.Size())
	assert.Equal(t, 5, list.GetLastElementNode().Val)
	assert.Equal(t, 9, node.Next.Val)
}

func TestInsertAfterNil(t *testing.T) {
	list := linkedlist.NewCustomList[int]()

	assert.Panics(t, func() {
		list.InsertAfter(nil, 1)
	})
}

// RemoveFirst
func TestRemoveFirstSingle(t *testing.T) {
	list := linkedlist.NewCustomList[int]()

	fillListWithIntegers(list, 5)

	list.RemoveFirst()

	assert.Equal(t, 1, list.GetFirst())
	assert.Equal(t, 4, list.Size())
}

func TestRemoveFirstAll(t *testing.T) {
	list := linkedlist.NewCustomList[int]()

	fillListWithIntegers(list, 5)

	for list.Size() > 0 {
		list.RemoveFirst()
	}

	assert.Equal(t, 0, list.Size())
}

// RemoveNode
func TestRemoveNodeSingleLast(t *testing.T) {
	list := linkedlist.NewCustomList[int]()

	fillListWithIntegers(list, 5)

	node := list.GetLastElementNode()

	list.RemoveNode(node)

	assert.Equal(t, 3, list.GetLastElementNode().Val)
	assert.Equal(t, 4, list.Size())
}

func TestRemoveNodeSingleBetween(t *testing.T) {
	list := linkedlist.NewCustomList[int]()

	fillListWithIntegers(list, 5)

	node := list.GetLastElementNode()

	fillListWithIntegers(list, 5)

	list.RemoveNode(node)

	assert.Equal(t, 9, list.Size())
}
