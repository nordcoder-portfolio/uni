package linkedlist

import "iter"

// implementation without error handling

type CustomList[T any] interface {
	// Append O(1)
	Append(element T)

	// InsertFirst O(1)
	InsertFirst(element T)

	// InsertAfter O(1)
	InsertAfter(prevNode *CustomListNode[T], element T) *CustomListNode[T]

	// GetLastElementNode O(1)
	GetLastElementNode() *CustomListNode[T]

	// GetFirstElementNode O(1)
	GetFirstElementNode() *CustomListNode[T]

	// Get O(n)
	Get(idx int) T

	// GetFirst O(1)
	GetFirst() T

	// RemoveNode O(1)
	RemoveNode(node *CustomListNode[T])

	// RemoveFirst O(1)
	RemoveFirst()

	// Size O(1)
	Size() int

	// AllReversed O(n)
	AllReversed() iter.Seq[T]
}

// CustomListNode represents main brick of linked list (node)
type CustomListNode[T any] struct {
	Val  T
	Prev *CustomListNode[T]
	Next *CustomListNode[T]
}

// newCustomListNode returns new node with given value, and uninitialized Next / Prev
func newCustomListNode[T any](val T, prev, next *CustomListNode[T]) *CustomListNode[T] {
	return &CustomListNode[T]{Val: val, Prev: prev, Next: next}
}

// customListImpl represents linked list itself
type customListImpl[T any] struct {
	first *CustomListNode[T]
	last  *CustomListNode[T]
	size  int
}

// NewCustomList returns new linked list pointer
func NewCustomList[T any]() CustomList[T] {
	return &customListImpl[T]{}
}

// Append appends given element and makes it the last
func (list *customListImpl[T]) Append(element T) {
	list.size++
	if list.first == nil { // if list is empty
		list.createFirstElement(element)
		return
	}
	list.last.Next = newCustomListNode[T](element, list.last, nil) // create new node
	list.last = list.last.Next                                     // attach to the last (<-) and change last
}

// InsertFirst makes given element first in list
func (list *customListImpl[T]) InsertFirst(element T) {
	list.size++
	if list.first == nil { // if list is empty
		list.createFirstElement(element)
		return
	}
	list.first.Prev = newCustomListNode[T](element, nil, list.first) // create new node
	list.first = list.first.Prev                                     // change first pointer
}

// InsertAfter inserts given element after given node and returns it's element node pointer
func (list *customListImpl[T]) InsertAfter(node *CustomListNode[T], element T) *CustomListNode[T] {
	if node == nil {
		panic("can't insert after nil")
	}

	if node == list.last { // easy case without
		list.Append(element) // increments size btw
		return list.GetLastElementNode()
	}

	list.size++

	oldNext := node.Next

	node.Next = newCustomListNode[T](element, node, oldNext)
	oldNext.Prev = node.Next
	return node.Next
}

// createFirstElement (helper) got rid of boilerplate code
func (list *customListImpl[T]) createFirstElement(element T) {
	list.first = newCustomListNode[T](element, nil, nil)
	list.last = list.first
}

// GetLastElementNode returns pointer on last node in list :0
func (list *customListImpl[T]) GetLastElementNode() *CustomListNode[T] {
	return list.last
}

// GetFirstElementNode returns pointer on first node in list :0
func (list *customListImpl[T]) GetFirstElementNode() *CustomListNode[T] {
	return list.first
}

// Get returns value of node with index=idx
func (list *customListImpl[T]) Get(idx int) T {
	return list.getNodeByIdx(idx).Val
}

// GetFirst returns value of the first element in list
func (list *customListImpl[T]) GetFirst() T {
	return list.first.Val
}

// RemoveNode removes given node from list
func (list *customListImpl[T]) RemoveNode(node *CustomListNode[T]) { // I've tried dummy head/tail, was too slow
	list.size--
	if node.Prev == nil && node.Next == nil { // if 1 element
		list.first = nil // just
		list.last = nil  // give some work to cleaner Jeff
	} else if node.Prev == nil { // if first element
		node.Next.Prev = nil   // Jeff??
		list.first = node.Next // make first element Next
	} else if node.Next == nil { // if last element
		node.Prev.Next = nil
		list.last = node.Prev
	} else {
		node.Prev.Next = node.Next
		node.Next.Prev = node.Prev
	}
}

// RemoveFirst removes first element from list
func (list *customListImpl[T]) RemoveFirst() {
	list.RemoveNode(list.first)
}

// Size returns size of the list
func (list *customListImpl[T]) Size() int {
	return list.size
}

func (list *customListImpl[T]) AllReversed() iter.Seq[T] {
	return func(yield func(T) bool) {
		cur := list.last

		for range list.Size() {
			if !yield(cur.Val) {
				return
			}
			cur = cur.Prev
		}
	}
}

// getNodeByIdx returns pointer on node w/ index=idx
func (list *customListImpl[T]) getNodeByIdx(idx int) *CustomListNode[T] {
	counter := 0
	current := list.first
	for counter < idx {
		counter++
		current = current.Next
	}
	return current
}
