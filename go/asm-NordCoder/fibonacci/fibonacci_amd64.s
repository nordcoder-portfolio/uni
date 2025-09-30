#include "textflag.h"

// func Fibonacci(n uint64) uint64
TEXT ·Fibonacci(SB), NOSPLIT, $0
    MOVQ n+0(FP), R8 // target number (n)

    CMPQ R8, $0 // if n == 0
    JE zero_case // jump to zero case

    CMPQ R8, $1  // if n == 1
    JE one_case// jump to one case

    XORQ AX, AX // set a to 0
    MOVQ $1, BX // set b to 1

    SUBQ $1, R8 // dec n
loop_start:
    CMPQ R8, $0 // if n == 0
    JE loop_end // end loop

    MOVQ BX, CX // temp value (c)
    ADDQ AX, BX // b += a
    MOVQ CX, AX // a = c

    SUBQ $1, R8 // dec n

    JMP loop_start

loop_end:
    MOVQ BX, ret+8(FP) // set return value to b
    RET // exit

zero_case:
    MOVQ $0, ret+8(FP) // set return value to zero
    RET // exit

one_case:
    MOVQ $1, ret+8(FP) // set return value to one
    RET // exit

