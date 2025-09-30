#include "textflag.h"

// func SumSlice(s []int32) int64
TEXT ·SumSlice(SB), NOSPLIT, $0
    MOVQ arrptr+0(FP), SI // arr pointer
    MOVQ arrlength+8(FP), CX // arr length

    XORQ AX, AX // clear accumulator (used mb)

loop:
    CMPQ CX, $0 // if arrsize == 0
    JE done // endloop

    MOVLQSX (SI), DX // element with sign extend
    ADDQ $4, SI  // move arr pointer
    SUBQ $1, CX  // decrement arr size

    ADDQ DX, AX // increase sum
    JMP loop

done:
    MOVQ AX, ret+24(FP)
    RET




