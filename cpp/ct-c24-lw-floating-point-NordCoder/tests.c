#include "IO.h"
#include "utils.h"

#include <operations.h>
#include <stdlib.h>
#include <tests.h>
#include <time.h>
#include <fenv.h>

void print_binary(uint64_t n)
{
	if (n == 0)
	{
		printf("0\n");
		return;
	}
	int bits[sizeof(n) * 8];
	int i = 0;
	while (n > 0)
	{
		bits[i] = n % 2;
		n /= 2;
		i++;
	}
	for (int j = i - 1; j >= 0; j--)
	{
		printf("%d", bits[j]);
	}
	printf("\n");
}

int assertion(float_cast expected, custom_float actual, float_cast first, float_cast second)
{
	if (!(expected.parts.sign == actual.sign && expected.parts.exponent == actual.exponent &&
		  expected.parts.mantissa == actual.mantissa) &&
		!(IS_NAN(actual, 'f')))
	{
		fprintf(stdout, "WRONG!\n");
		printf("FIRST: sign %d exp %d mant %d ", first.parts.sign, first.parts.exponent, first.parts.mantissa);
		print_binary(first.parts.mantissa);
		printf("SECOND: sign %d exp %d mant %d ", second.parts.sign, second.parts.exponent, second.parts.mantissa);
		print_binary(second.parts.mantissa);
		printf("ACTUAL: sign %d exp %d mant ", actual.sign, actual.exponent);
		print_binary(actual.mantissa);
		printf("diff %lld \n", (int64_t)actual.mantissa - expected.parts.mantissa);
		printf("EXPECTED: sign %d exp %d mant %d ", expected.parts.sign, expected.parts.exponent, expected.parts.mantissa);
		print_binary(expected.parts.mantissa);
		return 1;
	}
	return 0;
}


void tester()
{
	uint32_t counter = 0;
	uint32_t fail_counter = 0;
	uint32_t smaller_counter = 0;
	for (float i = -500; i < 500; i += 0.1)
	{
		for (float j = -1230; j < 1230; j += 0.1)
		{
			counter++;
			float_cast first = { .f = i };
			float_cast second = { .f = j };
			float_cast m = { .f = (i - j) };
			custom_float my_first;
			custom_float my_second;
			my_first.sign = first.parts.sign;
			my_first.mantissa = first.parts.mantissa;
			my_first.exponent = first.parts.exponent;
			my_second.sign = second.parts.sign;
			my_second.mantissa = second.parts.mantissa;
			my_second.exponent = second.parts.exponent;
			custom_float result = sub(my_first, my_second, 1, 'f');
			int check = assertion(m, result, first, second);
			if (check)
			{
				printf("%f %f %f\n", i, j, i - j);
				fail_counter++;
				smaller_counter += (m.parts.mantissa > result.mantissa) ? 1 : 0;
			}
		}
	}
	printf("PASSED %d OF %d TESTS\n", counter - fail_counter, counter);
	printf("FAILED %d\n", fail_counter);
	printf("SMALLER %d\n", smaller_counter);
}

int assertion_half(float_cast_half expected, custom_float actual, float_cast_half first, float_cast_half second)
{
	if (!(expected.parts.sign == actual.sign && expected.parts.exponent == actual.exponent &&
		  expected.parts.mantissa == actual.mantissa) &&
		!(IS_NAN(actual, 'h')))
	{
		fprintf(stdout, "WRONG!\n");
		printf("FIRST: sign %d exp %d mant %d ", first.parts.sign, first.parts.exponent, first.parts.mantissa);
		print_binary(first.parts.mantissa);
		printf("SECOND: sign %d exp %d mant %d ", second.parts.sign, second.parts.exponent, second.parts.mantissa);
		print_binary(second.parts.mantissa);
		printf("ACTUAL: sign %d exp %d mant %d : ", actual.sign, actual.exponent, actual.mantissa);
		print_binary(actual.mantissa);
		printf("diff %lld exp diff %d \n",
			   (int64_t)actual.mantissa - expected.parts.mantissa,
			   actual.exponent - expected.parts.exponent);
		printf("EXPECTED: sign %d exp %d mant %d ", expected.parts.sign, expected.parts.exponent, expected.parts.mantissa);
		print_binary(expected.parts.mantissa);
		return 1;
	}
	return 0;
}

void random_test()
{
	fesetround(FE_DOWNWARD);
	uint32_t counter = 0;
	uint32_t fail_counter = 0;
	srand(time(NULL));
	uint64_t bound = 100000000;
	while (counter < bound)
	{
		if (counter % 100000000 == 0) {
			printf("%d / %llu tests\n", counter, bound);
		}
		uint32_t first = rand() * rand() * 100032312;
		uint32_t second = rand()  * 100032312;
		custom_float first_cf;
		custom_float second_cf;
		custom_float result;
		float_cast f1;
		float_cast f2;
		get_normal_representation(&first_cf, first, 'f');
		get_normal_representation(&second_cf, second, 'f');
		first_cf.sign = 0;
		second_cf.sign = 0;
		f1.parts.sign = first_cf.sign;
		f2.parts.sign = second_cf.sign;
		f1.parts.exponent = first_cf.exponent;
		f2.parts.exponent = second_cf.exponent;
		f1.parts.mantissa = first_cf.mantissa;
		f2.parts.mantissa = second_cf.mantissa;
		result = mul(first_cf, second_cf, 3, 'f');
		float_cast r = { .f = (f1.f * f2.f) };
		int check = assertion(r, result, f1, f2);
		if (check)
		{
			printf("%f %f %f\n", f1.f, f2.f, f1.f + f2.f);
			fail_counter++;
		}
		counter += 1;
	}
	printf("PASSED %d OF %d TESTS\n", counter - fail_counter, counter);
	printf("FAILED %d\n", fail_counter);
}

void random_test_half()
{
	//fesetround(FE_DOWNWARD);
	uint32_t counter = 0;
	uint32_t fail_counter = 0;
	srand(time(NULL));
	uint64_t bound = 1000000000;
	while (counter < bound)
	{
		if (counter % 100000000 == 0) {
			printf("%d / %llu tests\n", counter, bound);
		}
		uint32_t first = rand() * 100032312;
		uint32_t second = rand() * rand() * rand() * rand() * rand() * rand() * rand() * 100032312;
		custom_float first_cf;
		custom_float second_cf;
		custom_float result;
		float_cast_half f1;
		float_cast_half f2;
		get_normal_representation(&first_cf, first, 'h');
		get_normal_representation(&second_cf, second, 'h');
		f1.parts.sign = first_cf.sign;
		f2.parts.sign = second_cf.sign;
		f1.parts.exponent = first_cf.exponent;
		f2.parts.exponent = second_cf.exponent;
		f1.parts.mantissa = first_cf.mantissa;
		f2.parts.mantissa = second_cf.mantissa;
		result = sub(first_cf, second_cf, 1, 'h');
		float_cast_half r = { .f = (f1.f - f2.f) };
		int check = assertion_half(r, result, f1, f2);
		if (check)
		{
			printf("%f %f %f\n", (float)f1.f, (float)f2.f, (float)f1.f + f2.f);
			fail_counter++;
		}
		counter += 1;
	}
	printf("PASSED %d OF %d TESTS\n", counter - fail_counter, counter);
	printf("FAILED %d\n", fail_counter);
}

void tester_half()
{
	uint32_t counter = 0;
	uint32_t fail_counter = 0;
	for (_Float16 i = -500; i < 200; i += 0.626)
		for (_Float16 j = -200; j < 500; j += 0.2117)
		{
			counter++;
			float_cast_half first = { .f = i };
			float_cast_half second = { .f = j };
			float_cast_half m = { .f = (i / j) };
			custom_float my_first;
			custom_float my_second;
			my_first.sign = first.parts.sign;
			my_first.mantissa = first.parts.mantissa;
			my_first.exponent = first.parts.exponent;
			my_second.sign = second.parts.sign;
			my_second.mantissa = second.parts.mantissa;
			my_second.exponent = second.parts.exponent;
			custom_float result = division(my_first, my_second, 1, 'h');
			int check = assertion_half(m, result, first, second);
			if (check)
			{
				printf("%f %f %f\n", (float)i, (float)j, (float)i - j);
				fail_counter++;
			}
		}
	printf("PASSED %d OF %d TESTS\n", counter - fail_counter, counter);
	printf("FAILED %d\n", fail_counter);
}

void quick_test() {
	//fesetround(FE_DOWNWARD);
	float a = -2.3936032E28f;
	float b = -847.3589f;
	float_cast first = { .f = a };
	float_cast second = { .f = b };
	float_cast m = { .f = a * b };
	custom_float my_first;
	custom_float my_second;
	my_first.sign = first.parts.sign;
	my_first.mantissa = first.parts.mantissa;
	my_first.exponent = first.parts.exponent;
	my_second.sign = second.parts.sign;
	my_second.mantissa = second.parts.mantissa;
	my_second.exponent = second.parts.exponent;
	custom_float result = mul(my_first, my_second, 1, 'f');
	printf("%d %d %d\n", result.sign, result.exponent, result.mantissa);
	assertion(m, result, first, second);
}

void quick_test_half() {
	fesetround(FE_UPWARD);

	float_cast_half f1;
	float_cast_half f2;
	custom_float first_cf;
	custom_float second_cf;

	get_normal_representation(&first_cf, 0xd42, 'h');
	get_normal_representation(&second_cf, 0x7000, 'h');

	f1.parts.sign = first_cf.sign;
	f2.parts.sign = second_cf.sign;
	f1.parts.exponent = first_cf.exponent;
	f2.parts.exponent = second_cf.exponent;
	f1.parts.mantissa = first_cf.mantissa;
	f2.parts.mantissa = second_cf.mantissa;
	float_cast_half r = { .f = (f1.f - f2.f) };
	custom_float result = sub(first_cf, second_cf, 2, 'h');
	printf("%d %d %d\n", r.parts.sign, r.parts.exponent, r.parts.mantissa);
	printf("%d %d %d\n", result.sign, result.exponent, result.mantissa);
	print_result(result, 'h');
	assertion_half(r, result, f1, f2);
}

bool test_float(custom_float first_cf, custom_float second_cf, custom_float result) {
	float_cast_half f1;
	float_cast_half f2;
	f1.parts.sign = first_cf.sign;
	f2.parts.sign = second_cf.sign;
	f1.parts.exponent = first_cf.exponent;
	f2.parts.exponent = second_cf.exponent;
	f1.parts.mantissa = first_cf.mantissa;
	f2.parts.mantissa = second_cf.mantissa;
	float_cast_half r = { f1.f - f2.f };
	if (assertion_half(r, result, f1, f2))
		return true;
}