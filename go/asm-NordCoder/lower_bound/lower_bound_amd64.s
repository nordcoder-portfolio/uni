#include "textflag.h"

// func LowerBound(slice []int64, value int64) int64
TEXT ·LowerBound(SB), NOSPLIT, $0
    MOVQ arrptr+0(FP), SI // arr pointer
    MOVQ len+8(FP), CX // arr length
    MOVQ len+24(FP), AX // target

    XORQ DX, DX // set pointer to zero (mb used)


loop_start:
    CMPQ DX, CX // if pointer >= length
    JGE loop_end // end loop

    MOVQ (SI), R8 // get current element
    ADDQ $8, SI // move arrptr

    CMPQ R8, AX // comparing current element with target
    JE equal_case // if equal jump to equal_case

    CMPQ R8, AX // comparing current element with target
    JG greater_case

    ADDQ $1, DX

    JMP loop_start

equal_case:
    MOVQ DX, ret+32(FP) // set return value to current pointer
    RET // exit

greater_case:
    SUBQ $1, DX // dec pointer
    MOVQ DX, ret+32(FP) // set return value to current pointer
    RET // exit

loop_end:
    SUBQ $1, CX // last element pointer
    MOVQ CX, ret+32(FP)
    RET





