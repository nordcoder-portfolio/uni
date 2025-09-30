#ifndef LAB3_STRUCTS_H
#define LAB3_STRUCTS_H
#include "bucket_storage.hpp"
#include "my_helpers.h"

#include <cstdint>
#include <new>
#include <stdlib.h>
#include <utility>

namespace bs_ns
{
	template< typename T >
	class Iterator;
	template< typename T >
	class ConstIterator;
	template< typename T >
	class BucketStorage;

	template< typename T >
	struct Node
	{
		int64_t prev_idx;
		int64_t next_idx;
		int64_t idx;
		std::size_t order_number;
		T value;
	};

	template< typename T >
	class Block
	{
		friend BucketStorage< T >;
		friend Iterator< T >;
		friend ConstIterator< T >;

	  public:
		Block(std::size_t capacity, BucketStorage< T > *bucket_storage, Block *prev_block, std::size_t comparison_number);

		~Block();

		template< typename U >
		Iterator< T > b_insert(U &&value);

		Iterator< T > b_erase(std::size_t idx);

		std::size_t block_size();

		Iterator< T > b_begin();

	  private:
		Block *prev_block;
		Block *next_block = nullptr;
		Node< T > *begin = nullptr;
		Node< T > *end = nullptr;
		StackNode< Block< T > * > *its_available_stack_pointer = nullptr;
		std::size_t next_free_pos = 0;
		BucketStorage< T > *this_bucket_storage;
		std::size_t size = 0;
		std::size_t capacity;
		Node< T > *data;
		CustomStack< std::size_t > deleted_positions;
		std::size_t comparison_number;
	};
	template< typename T >
	Iterator< T > Block< T >::b_begin()
	{
		return Iterator< T >(this_bucket_storage, this, begin->idx);
	}
	template< typename T >
	std::size_t Block< T >::block_size()
	{
		return size;
	}
	template< typename T >
	Iterator< T > Block< T >::b_erase(std::size_t idx)
	{
		if (size > 1)
		{
			if (begin->idx == idx)
			{
				data[begin->next_idx].prev_idx = -1;
				begin = &data[begin->next_idx];
			}
			else if (end->idx == idx)
			{
				data[end->prev_idx].next_idx = -1;
				end = &data[end->prev_idx];
			}
			else
			{
				data[data[idx].prev_idx].next_idx = data[idx].next_idx;
				data[data[idx].next_idx].prev_idx = data[idx].prev_idx;
			}
		}

		int32_t to_ret = -1;
		if (data[idx].next_idx != -1)
			to_ret = data[idx].next_idx;
		data[idx].~Node< T >();
		size--;
		deleted_positions.push(&idx);
		if (to_ret != -1)
		{
			return Iterator< T >(this_bucket_storage, this, to_ret);
		}
		else if (next_block != nullptr)
		{
			return Iterator< T >(this_bucket_storage, next_block, next_block->begin->idx);
		}
		else
		{
			return Iterator< T >(this_bucket_storage, nullptr, capacity);
		}
	}
	template< typename T >
	template< typename U >
	Iterator< T > Block< T >::b_insert(U &&value)
	{
		int64_t prev_idx = -1;
		int64_t next_idx = -1;
		int64_t this_idx = -1;
		std::size_t order_num = 0;
		if (size == 0)
		{
			this_idx = 0;
			next_free_pos++;
			begin = &data[0];
		}
		else
		{
			if (next_free_pos != capacity)
			{
				this_idx = next_free_pos;
				next_free_pos++;
			}
			else
			{
				this_idx = deleted_positions.top();
				deleted_positions.pop();
			}
			prev_idx = end->idx;
			order_num = end->order_number + 1;
			end->next_idx = this_idx;
		}
		new (&data[this_idx]) Node< T >{ prev_idx, next_idx, this_idx, order_num, std::forward< U >(value) };
		size++;
		end = &data[this_idx];
		return Iterator< T >(this_bucket_storage, this, this_idx);
	}
	template< typename T >
	Block< T >::~Block()
	{
		if (size > 0)
		{
			Iterator< T > it = Iterator(this_bucket_storage, this, begin->idx);
			it = b_erase(begin->idx);
			while (it.this_block == this)
				it = b_erase(it.pos_in_block);
		}
		free(data);
	}
	template< typename T >
	Block< T >::Block(std::size_t capacity, BucketStorage< T > *bucket_storage, Block *prev_block, std::size_t comparison_number) :
		prev_block(prev_block), this_bucket_storage(bucket_storage), capacity(capacity), comparison_number(comparison_number)
	{
		data = static_cast< Node< T > * >(malloc(sizeof(Node< T >) * capacity));
		if (data == nullptr)
			throw std::bad_alloc();
	}
}	 // namespace bs_ns
#endif	  // LAB3_STRUCTS_H
