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
        float POW(operands) = 5;
        float SQRT(float)   = 6;
        float LOG(float)    = 7;
        float SIN(float)    = 8;
        float COS(float)    = 9;
        float TAN(float)    = 10;
    } = 1;
} = 0x20000021;
