#include <stdbool.h>
#include <stdint.h>
#include <stdio.h>

#define M31 2147483647	  // сделано макросом

uint8_t calc_length(uint32_t n)
{
	uint8_t length = 0;
	do	  // if убран
	{
		n /= 10;
		length++;
	} while (n != 0);

	return length;
}

uint32_t factorial_f(uint16_t n, uint16_t pred_n, uint32_t pred_factorial)
{
	uint64_t res = 1;				  // fixed width type
	if (pred_n + 1 == n && n != 0)	  // if убран
	{
		res = pred_factorial;
		res *= n;
		res %= M31;
		return (uint32_t)res;
	}
	uint16_t i = 1;
	while (i <= n && i != 0)
	{
		res %= M31;
		res *= i;
		i++;
	}
	// лишние действия убраны
	return (uint32_t)(res % M31);
}

void print_space(uint16_t n)
{
	for (uint16_t i = 0; i < n; i++)
	{
		printf(" ");
	}
}

void print_sep(uint16_t length1, uint16_t length2)
{
	printf("+");
	for (uint16_t i = 0; i < length1; i++)
	{
		printf("-");
	}
	printf("+");
	for (uint16_t i = 0; i < length2; i++)
	{
		printf("-");
	}
	printf("+\n");
}

void print_num_header_row(uint16_t num, uint32_t factorial, int16_t alignment, uint16_t num_col_width, uint16_t factorial_col_width, bool header_num_flag)
{
	uint8_t space_before_num, space_after_num, space_before_fact, space_after_fact;
	if (alignment == -1)
	{
		space_before_num = 1;
		space_before_fact = 1;
		space_after_num = num_col_width - calc_length(num) - 1;
		space_after_fact = factorial_col_width - calc_length(factorial) - 1;
	}
	else if (alignment == 0)
	{
		uint8_t num_length = calc_length(num);
		uint8_t factorial_length = calc_length(factorial);
		uint8_t space_num_half = (num_col_width - num_length) >> 1;	   // битовые, вынесено в переменную
		if (((num_col_width - num_length) & 1) == 0)				   // битовые
		{
			space_before_num = space_after_num = space_num_half;
		}
		else
		{
			space_before_num = space_num_half + 1;
			space_after_num = space_num_half;
		}
		uint8_t space_fact_half = (factorial_col_width - factorial_length) >> 1;	// битовые, вынесено в переменную
		if (((factorial_col_width - factorial_length) & 1) == 0)	// битовые
		{
			space_before_fact = space_after_fact = space_fact_half;
		}
		else
		{
			space_before_fact = space_fact_half + 1;
			space_after_fact = space_fact_half;
		}
	}
	else
	{
		space_after_num = 1;
		space_after_fact = 1;
		space_before_num = num_col_width - calc_length(num) - 1;
		space_before_fact = factorial_col_width - calc_length(factorial) - 1;
	}
	printf("|");
	print_space(space_before_num);
	if (header_num_flag)
	{
		printf("%hu", num);
	}
	else
	{
		printf("n");
	}
	print_space(space_after_num);
	printf("|");
	print_space(space_before_fact);
	if (header_num_flag)
	{
		printf("%d", factorial);
	}
	else
	{
		printf("n!");
	}
	print_space(space_after_fact);
	printf("|\n");
}

int main(void)
{
	int32_t start;
	int32_t end;
	int8_t align;	 // changed
	int8_t n = scanf("%i %i %hhd", &start, &end, &align);
	if (n != 3)
	{
		fprintf(stderr, "You should input 3 integers");
		return 1;
	}
	if (start < 0 || end < 0)
	{
		fprintf(stderr, "start & end numbers should be >= 0");
		return 1;
	}
	if (start > 65535 || end > 65535)
	{
		fprintf(stderr, "start & end should fit uint16 type");
		return 1;
	}
	if (align < -1 || align > 1)
	{
		fprintf(stderr, "align is incorrect!");
		return 1;
	}
	uint16_t pred_n = 0;
	uint32_t pred_factorial = 1;	// local variables
	if (start <= end)
	{
		uint8_t num_col_width = calc_length(end) + 2;
		uint8_t factorial_col_width = 0;
		for (uint16_t i = start; i <= end; i++)	   // preprocess max length factorial
		{
			pred_factorial = factorial_f(i, pred_n, pred_factorial);
			uint8_t length = calc_length(pred_factorial);
			pred_n = i;
			if (length > factorial_col_width)
			{
				factorial_col_width = length;
			}
		}
		if (factorial_col_width == 1)	 // cause n!
		{
			factorial_col_width = 2;
		}
		factorial_col_width += 2;
		print_sep(num_col_width, factorial_col_width);
		print_num_header_row(1, 10, align, num_col_width, factorial_col_width, 0);	  // header
		print_sep(num_col_width, factorial_col_width);
		for (uint16_t i = start; i <= end; i++)
		{
			pred_factorial = factorial_f(i, pred_n, pred_factorial);
			print_num_header_row(i, pred_factorial, align, num_col_width, factorial_col_width, 1);
			pred_n = i;
		}
		print_sep(num_col_width, factorial_col_width);
	}
	else
	{
		uint8_t num_col_width = 7;
		uint8_t factorial_col_width = 12;	 // preprocessing is unneeded because 65535 is definitely used in this
											 // case, and it has max length
		print_sep(num_col_width, factorial_col_width);
		print_num_header_row(1, 10, align, num_col_width, factorial_col_width, 0);	  // header
		print_sep(num_col_width, factorial_col_width);
		for (uint16_t i = start; i != 0; i++)	 // no useless if anymore!
		{
			pred_factorial = factorial_f(i, pred_n, pred_factorial);
			print_num_header_row(i, pred_factorial, align, num_col_width, factorial_col_width, 1);
			pred_n = i;
		}
		for (uint16_t i = 0; i <= end; i++)
		{
			pred_factorial = factorial_f(i, pred_n, pred_factorial);
			print_num_header_row(i, pred_factorial, align, num_col_width, factorial_col_width, 1);
			pred_n = i;
		}
		print_sep(num_col_width, factorial_col_width);
	}
	return 0;
}
