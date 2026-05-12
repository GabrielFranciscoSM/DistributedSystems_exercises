struct operands {
    float op1;
    float op2;
};

program CALC_BACKEND_PROG {
    version CALC_BACKEND_VERS {
        float ADD(operands) = 1;
        float SUB(operands) = 2;
        float MUL(operands) = 3;
        float DIV(operands) = 4;
    } = 1;
} = 0x20000021;
