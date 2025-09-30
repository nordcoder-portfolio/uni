#ifndef LAB3_ITERATORS_H
#define LAB3_ITERATORS_H

#include "structs.h"

#include <iterator>
#include <stdexcept>

namespace bs_ns
{
	template< typename T >
	class Iterator
	{
		friend BucketStorage< T >;
		friend Block< T >;

	  public:
		using iterator_category = std::bidirectional_iterator_tag;
		using value_type = T;
		using difference_type = std::ptrdiff_t;
		using pointer = T *;
		using reference = T &;

		Iterator(const BucketStorage< T > *storage, Block< T > *block, int32_t pos_in_block);
		Iterator(const Iterator &other);
		Iterator() = default;

		Iterator< T > operator++(int);

		Iterator< T > operator++();

		Iterator< T > operator--(int);

		Iterator< T > operator--();

		bool operator==(const Iterator< T > &other) const;

		bool operator!=(const Iterator< T > &other) const;

		bool operator>(const Iterator< T > &other) const;

		bool operator<(const Iterator< T > &other) const;

		bool operator<=(const Iterator< T > &other) const;

		bool operator>=(const Iterator< T > &other) const;

		Iterator< T > &operator=(const Iterator< T > &other);

		T &operator*();

		T *operator->();

		operator ConstIterator< T >();

	  private:
		bool is_valid();
		bool is_end() const;

	  protected:
		const BucketStorage< T > *this_storage = nullptr;
		Block< T > *this_block = nullptr;
		int32_t pos_in_block = -1;
	};
	template< typename T >
	Iterator< T >::Iterator(const Iterator &other) :
		this_storage(other.this_storage), this_block(other.this_block), pos_in_block(other.pos_in_block)
	{
	}

	template< typename T >
	Iterator< T >::operator ConstIterator< T >()
	{
		return ConstIterator< T >(this_storage, this_block, pos_in_block);
	}
	template< typename T >
	T *Iterator< T >::operator->()
	{
		if (is_end() || !is_valid())
			throw std::out_of_range("iterator's out of range");
		return &this_block->data[pos_in_block].value;
	}
	template< typename T >
	T &Iterator< T >::operator*()
	{
		if (is_end() || !is_valid())
			throw std::out_of_range("iterator's out of range");
		return this->this_block->data[this->pos_in_block].value;
	}
	template< typename T >
	Iterator< T > &Iterator< T >::operator=(const Iterator< T > &other)
	{
		if (this != &other)
		{
			this_storage = other.this_storage;
			this_block = other.this_block;
			pos_in_block = other.pos_in_block;
		}
		return *this;
	}
	template< typename T >
	bool Iterator< T >::operator>=(const Iterator< T > &other) const
	{
		return !(*this < other);
	}
	template< typename T >
	bool Iterator< T >::operator<=(const Iterator< T > &other) const
	{
		return !(*this > other);
	}
	template< typename T >
	bool Iterator< T >::operator<(const Iterator< T > &other) const
	{
		return !(*this > other) && (*this != other);
	}
	template< typename T >
	bool Iterator< T >::operator>(const Iterator< T > &other) const
	{
		if (is_end() && other.is_end())
			return false;
		else if (is_end())
		{
			return true;
		}
		else if (other.is_end())
			return false;
		return (this_block->comparison_number > other.this_block->comparison_number) ||
			   (this_block->comparison_number == other.this_block->comparison_number &&
				this_block->data[pos_in_block].order_number > other.this_block->data[other.pos_in_block].order_number);
	}
	template< typename T >
	bool Iterator< T >::operator!=(const Iterator< T > &other) const
	{
		return !(*this == other);
	}
	template< typename T >
	bool Iterator< T >::operator==(const Iterator< T > &other) const
	{
		return (this_block == other.this_block) && (pos_in_block == other.pos_in_block) && (this_storage == other.this_storage);
	}
	template< typename T >
	Iterator< T > Iterator< T >::operator--()
	{
		if (is_valid())
		{
			if (pos_in_block != this_block->begin->idx)
			{
				pos_in_block = this_block->data[pos_in_block].prev_idx;
			}
			else if (this_block->prev_block != nullptr)
			{
				this_block = this_block->prev_block;
				pos_in_block = this_block->end->idx;
			}
			else
			{
				this_block = nullptr;
				pos_in_block = -1;
			}
		}
		else
		{
			if (pos_in_block == this_storage->block_capacity)
			{
				if (this_storage->last)
				{
					this_block = this_storage->last;
					pos_in_block = this_block->end->idx;
				}
				else
				{
					this_block = nullptr;
					pos_in_block = this_storage->block_capacity;
				}
			}
			else
			{
				pos_in_block--;
			}
		};
		return *this;
	}
	template< typename T >
	Iterator< T > Iterator< T >::operator--(int)
	{
		Iterator< T > to_ret(*this);
		--(*this);
		return to_ret;
	}
	template< typename T >
	Iterator< T > Iterator< T >::operator++()
	{
		if (is_valid())
		{
			if (pos_in_block != this_block->end->idx)
			{
				pos_in_block = this_block->data[pos_in_block].next_idx;
			}
			else if (this_block->next_block != nullptr)
			{
				this_block = this_block->next_block;
				pos_in_block = this_block->begin->idx;
			}
			else
			{
				pos_in_block = this_storage->block_capacity;
				this_block = nullptr;
			}
		}
		else
		{
			if (pos_in_block == -1)
			{
				this_block = this_storage->first;
				pos_in_block = this_block->begin->idx;
			}
			else
			{
				pos_in_block++;
			}
		}
		return *this;
	}
	template< typename T >
	Iterator< T > Iterator< T >::operator++(int)
	{
		Iterator< T > to_ret(*this);
		++(*this);
		return to_ret;
	}
	template< typename T >
	Iterator< T >::Iterator(const BucketStorage< T > *storage, Block< T > *block, int32_t pos_in_block) :
		this_storage(storage), this_block(block), pos_in_block(pos_in_block)
	{
	}
	template< typename T >
	bool Iterator< T >::is_end() const
	{
		return this_block == nullptr && pos_in_block == this_storage->block_capacity;
	}
	template< typename T >
	bool Iterator< T >::is_valid()
	{
		return pos_in_block >= 0 && pos_in_block < this_storage->block_capacity;
	}

	template< typename T >
	class ConstIterator : public Iterator< T >
	{
	  public:
		ConstIterator(const BucketStorage< T > *storage, Block< T > *block, int32_t pos_in_block);
		ConstIterator();

		ConstIterator< T > operator++();

		ConstIterator< T > operator++(int a);

		ConstIterator< T > operator--();

		ConstIterator< T > operator--(int);

		const T &operator*();

		const T *operator->();
	};
	template< typename T >
	const T *ConstIterator< T >::operator->()
	{
		return &this->this_block->data[this->pos_in_block].value;
	}
	template< typename T >
	const T &ConstIterator< T >::operator*()
	{
		return this->this_block->data[this->pos_in_block].value;
	}
	template< typename T >
	ConstIterator< T > ConstIterator< T >::operator--(int)
	{
		Iterator< T > it(*this);
		--(*this);
		return it;
	}
	template< typename T >
	ConstIterator< T > ConstIterator< T >::operator--()
	{
		Iterator< T > it(*this);
		(*this) = --it;
		return *this;
	}
	template< typename T >
	ConstIterator< T > ConstIterator< T >::operator++(int a)
	{
		Iterator< T > it(*this);
		++(*this);
		return it;
	}
	template< typename T >
	ConstIterator< T > ConstIterator< T >::operator++()
	{
		Iterator< T > it(*this);
		(*this) = ++it;
		return *this;
	}
	template< typename T >
	ConstIterator< T >::ConstIterator() : Iterator< T >()
	{
	}
	template< typename T >
	ConstIterator< T >::ConstIterator(const BucketStorage< T > *storage, Block< T > *block, int32_t pos_in_block) :
		Iterator< T >(storage, block, pos_in_block)
	{
	}
}	 // namespace bs_ns

#endif	  // LAB3_ITERATORS_H
