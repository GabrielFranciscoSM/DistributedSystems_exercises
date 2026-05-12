/* calculadora.x: Interfaz RPC para calculadora remota */

/* Estructura para operaciones con dos operandos */
struct operands {
    float op1;
    float op2;
};

program CALC_PROG {
    version CALC_VERS {
        float ADD(operands) = 1;        /* Suma */
        float SUB(operands) = 2;        /* Resta */
        float MUL(operands) = 3;        /* Multiplicación */
        float DIV(operands) = 4;        /* División */
    } = 1;
} = 0x20000010;
