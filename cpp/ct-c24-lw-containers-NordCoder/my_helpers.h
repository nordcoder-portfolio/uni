#ifndef LAB3_MY_HELPERS_H
#define LAB3_MY_HELPERS_H

#include <cstdint>

template< typename T >
struct StackNode
{
	T data;
	StackNode *prev = nullptr;
	StackNode *next = nullptr;

	StackNode(T value) : data(value) {}
};

template< typename T >
class CustomStack
{
  public:
	CustomStack() = default;

	~CustomStack();

	StackNode< T > *push(T *value);

	void remove(StackNode< T > *node);

	StackNode< T > *get_value(T *value) const noexcept;

	void pop();

	T top() const noexcept;

	void clear();

	int32_t size() const noexcept;

  private:
	int32_t size_ = 0;
	StackNode< T > *last = nullptr;
};
template< typename T >
int32_t CustomStack< T >::size() const noexcept
{
	return size_;
}
template< typename T >
void CustomStack< T >::clear()
{
	while (last)
		pop();
	size_ = 0;
}
template< typename T >
T CustomStack< T >::top() const noexcept
{
	return last->data;
}
template< typename T >
void CustomStack< T >::pop()
{
	if (last)
	{
		StackNode< T > *temp = last;

		if (last->prev != nullptr)
		{
			last->prev->next = nullptr;
			last = last->prev;
		}
		else
		{
			last = nullptr;
		}
		delete temp;

		size_--;
	}
}
template< typename T >
StackNode< T > *CustomStack< T >::get_value(T *value) const noexcept
{
	StackNode< T > *cur = last;
	while (cur)
	{
		if (cur->data == *value)
			return cur;
		cur = cur->prev;
	}
	return nullptr;
}
template< typename T >
void CustomStack< T >::remove(StackNode< T > *node)
{
	if (node->prev == nullptr && node->next == nullptr)
	{
		delete node;
		size_--;
		last = nullptr;
		return;
	}
	else if (node->prev == nullptr)
		node->next->prev = nullptr;
	else if (node->next == nullptr)
	{
		node->prev->next = nullptr;
		last = node->prev;
	}
	else
	{
		node->prev->next = node->next;
		node->next->prev = node->prev;
	}

	delete node;
	size_--;
}
template< typename T >
StackNode< T > *CustomStack< T >::push(T *value)
{
	auto *to_add = new StackNode< T >(*value);
	to_add->prev = last;
	if (last != nullptr)
		last->next = to_add;
	last = to_add;
	size_++;
	return to_add;
}
template< typename T >
CustomStack< T >::~CustomStack()
{
	clear();
}

#endif	  // LAB3_MY_HELPERS_H
