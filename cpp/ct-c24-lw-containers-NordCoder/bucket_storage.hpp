#ifndef LAB3_BUCKET_STORAGE_HPP
#define LAB3_BUCKET_STORAGE_HPP

#include "iterators.h"
#include "my_helpers.h"
#include "structs.h"

#include <cstdint>
#include <iostream>
#include <utility>

namespace bs_ns
{
	template< typename T >
	class BucketStorage
	{
		friend Iterator< T >;
		friend ConstIterator< T >;
		friend Block< T >;
		friend CustomStack< T >;

	  public:
		using iterator = Iterator< T >;
		using const_iterator = ConstIterator< T >;
		using value_type = T;
		using size_type = std::size_t;
		using difference_type = std::ptrdiff_t;
		using distance_type = std::ptrdiff_t;
		using reference = T &;
		using const_reference = const T &;
		using pointer = T *;
		using const_pointer = const T *;

		// default constructor
		BucketStorage() = default;

		// copy constructor
		BucketStorage(const BucketStorage &other);

		// move constructor
		BucketStorage(BucketStorage &&other) noexcept;

		// cap constructor
		explicit BucketStorage(size_type block_capacity);

		// destructor
		~BucketStorage();

		// copy assignment
		BucketStorage &operator=(const BucketStorage &other);

		// move assignment
		BucketStorage &operator=(BucketStorage &&other) noexcept;

		template< typename U >
		iterator insert(U &&value);

		iterator erase(const_iterator it);

		bool empty() const noexcept;

		size_type size() const noexcept;

		size_type capacity() const noexcept;

		void shrink_to_fit();

		void clear();

		void clear_blocks();

		void swap(BucketStorage &other) noexcept;

		iterator begin() noexcept;

		const_iterator begin() const noexcept;

		const_iterator cbegin() const noexcept;

		iterator end() noexcept;

		const_iterator end() const noexcept;

		const_iterator cend() const noexcept;

		iterator get_to_distance(iterator it, const distance_type distance) const noexcept;

		void print_all();

	  private:
		CustomStack< Block< T > * > *available_blocks = new CustomStack< Block< T > * >;
		size_type block_capacity = 64;
		size_type num_of_elements = 0;
		int32_t num_of_blocks = 0;
		Block< T > *first = nullptr;
		Block< T > *last = nullptr;

		void delete_block(Block< T > *block);
	};
	template< typename T >
	void BucketStorage< T >::print_all()
	{	 // debug
		iterator it = begin();
		Block< T > *prev_this_block = it.this_block;
		while (it != end())
		{
			std::cout << "(" << *it << " " << it.pos_in_block << ") ";
			++it;
			if (it.this_block != prev_this_block)
			{
				std ::cout << "| ";
				prev_this_block = it.this_block;
			}
		}
		std::cout << std::endl;
	}
	template< typename T >
	typename BucketStorage< T >::iterator BucketStorage< T >::get_to_distance(iterator it, const distance_type distance) const noexcept
	{	 // ok
		bool forward = distance > 0;
		distance_type dist = distance * (forward ? 1 : -1);
		for (size_type i = 0; i < dist; i++)
		{
			if (forward)
				it++;
			else
				it--;
		}
		return iterator(this, it.this_block, it.pos_in_block);
	}
	template< typename T >
	typename BucketStorage< T >::const_iterator BucketStorage< T >::cend() const noexcept
	{	 // ok
		return const_iterator(this, nullptr, block_capacity);
	}
	template< typename T >
	typename BucketStorage< T >::const_iterator BucketStorage< T >::end() const noexcept
	{
		return const_iterator(this, nullptr, block_capacity);
	}
	template< typename T >
	typename BucketStorage< T >::iterator BucketStorage< T >::end() noexcept
	{	 // ok
		return iterator(this, nullptr, block_capacity);
	}
	template< typename T >
	typename BucketStorage< T >::const_iterator BucketStorage< T >::cbegin() const noexcept
	{	 // ok
		if (!first)
			return end();
		return const_iterator(this, first, first->begin->idx);
	}
	template< typename T >
	typename BucketStorage< T >::const_iterator BucketStorage< T >::begin() const noexcept
	{
		if (!first)
			return end();
		return const_iterator(this, first, first->begin->idx);
	}
	template< typename T >
	typename BucketStorage< T >::iterator BucketStorage< T >::begin() noexcept
	{	 // ok
		if (!first)
			return end();
		return iterator(this, first, first->begin->idx);
	}
	template< typename T >
	void BucketStorage< T >::swap(BucketStorage &other) noexcept
	{
		std::swap(available_blocks, other.available_blocks);
		std::swap(block_capacity, other.block_capacity);
		std::swap(num_of_blocks, other.num_of_blocks);
		std::swap(num_of_elements, other.num_of_elements);
		std::swap(first, other.first);
		std::swap(last, other.last);
	}
	template< typename T >
	void BucketStorage< T >::clear_blocks()
	{
		if (first != nullptr)
		{
			Block< T > *start = first;
			while (start->next_block != nullptr)
			{
				Block< T > *temp = start->next_block;
				delete start;
				start = temp;
			}
			delete start;
		}
		first = nullptr;
		last = nullptr;
	}
	template< typename T >
	void BucketStorage< T >::clear()
	{	 // ok
		available_blocks->clear();
		clear_blocks();
		num_of_blocks = 0;
		num_of_elements = 0;
	}
	template< typename T >
	void BucketStorage< T >::shrink_to_fit()
	{
		if (available_blocks->size() == 1)
			return;
		while (num_of_blocks > (num_of_elements / block_capacity) + 1 && (num_of_blocks != (num_of_elements / block_capacity)))
		{
			if (last->size != block_capacity)
			{
				available_blocks->remove(available_blocks->get_value(&last));
				last->its_available_stack_pointer = nullptr;
			}
			else
			{
				iterator it = last->b_begin();
				T value = *it;
				last->b_erase(last->b_begin().pos_in_block);
				insert(std::move(value));
			}
			iterator it = last->b_begin();
			while (it != end() && available_blocks->size() != 0)
			{
				insert(std::move(*it));
				it = erase(it);
				iterator en = end();
			}
			if (last != nullptr)
			{
				last->its_available_stack_pointer = available_blocks->push(&last);
			}
		}
	}
	template< typename T >
	typename BucketStorage< T >::size_type BucketStorage< T >::capacity() const noexcept
	{	 // ok
		return num_of_blocks * block_capacity;
	}
	template< typename T >
	typename BucketStorage< T >::size_type BucketStorage< T >::size() const noexcept
	{
		return num_of_elements;
	}
	template< typename T >
	bool BucketStorage< T >::empty() const noexcept
	{
		return num_of_elements == 0;
	}
	template< typename T >
	BucketStorage< T > &BucketStorage< T >::operator=(BucketStorage &&other) noexcept
	{
		BucketStorage temp(std::move(other));
		temp.swap(*this);
		return *this;
	}
	template< typename T >
	BucketStorage< T > &BucketStorage< T >::operator=(const BucketStorage &other)
	{
		if (&other != this)
		{
			BucketStorage< T > temp(other);
			temp.swap(*this);
		}
		return *this;
	}
	template< typename T >
	BucketStorage< T >::~BucketStorage()
	{
		delete available_blocks;
		clear_blocks();
	}
	template< typename T >
	BucketStorage< T >::BucketStorage(size_type block_capacity) : block_capacity(block_capacity)
	{
	}
	template< typename T >
	BucketStorage< T >::BucketStorage(BucketStorage &&other) noexcept
	{
		other.swap(*this);
	}
	template< typename T >
	BucketStorage< T >::BucketStorage(const BucketStorage &other) : block_capacity(other.block_capacity)
	{
		const_iterator it = other.begin();
		while (it != other.end())
		{
			insert(*it);
			++it;
		}
	}
	template< typename T >
	template< typename U >
	typename BucketStorage< T >::iterator BucketStorage< T >::insert(U &&value)
	{
		if (num_of_elements == 0)
		{
			auto *block = new Block< T >(block_capacity, this, nullptr, 0);
			first = block;
			last = first;
			first->its_available_stack_pointer = available_blocks->push(&first);
			num_of_blocks++;
		}
		else if (available_blocks->size() == 0)
		{
			auto *b = new Block< T >(block_capacity, this, last, last->comparison_number + 1);
			last->next_block = b;
			last = b;
			last->its_available_stack_pointer = available_blocks->push(&last);
			num_of_blocks++;
		}

		iterator to_ret = available_blocks->top()->b_insert(std::forward< U >(value));
		if (available_blocks->top()->size == block_capacity)
		{
			available_blocks->top()->its_available_stack_pointer = nullptr;
			available_blocks->pop();
		}

		num_of_elements++;
		return to_ret;
	}
	template< typename T >
	typename BucketStorage< T >::iterator BucketStorage< T >::erase(const_iterator it)
	{
		iterator to_ret = it.this_block->b_erase(it.pos_in_block);
		num_of_elements--;
		if (it.this_block->size + 1 == block_capacity)
			it.this_block->its_available_stack_pointer = available_blocks->push(&(it.this_block));
		if (it.this_block->size == 0)
			delete_block(it.this_block);
		return to_ret;
	}

	template< typename T >
	void BucketStorage< T >::delete_block(Block< T > *block)
	{
		if (num_of_blocks == 1)
		{
			first = nullptr;
			last = nullptr;
			num_of_blocks--;
			if (block->its_available_stack_pointer)
			{
				available_blocks->remove(block->its_available_stack_pointer);
			}
			delete block;
			return;
		}
		if (block == first)
		{
			block->next_block->prev_block = nullptr;
			first = block->next_block;
		}
		else if (block == last)
		{
			block->prev_block->next_block = nullptr;
			last = last->prev_block;
		}
		else
		{
			block->prev_block->next_block = block->next_block;
			block->next_block->prev_block = block->prev_block;
		}
		num_of_blocks--;
		if (block->its_available_stack_pointer)
		{
			available_blocks->remove(block->its_available_stack_pointer);
		}
		delete block;
	}
}	 // namespace bs_ns
using namespace bs_ns;

#endif	  // LAB3_BUCKET_STORAGE_HPP
