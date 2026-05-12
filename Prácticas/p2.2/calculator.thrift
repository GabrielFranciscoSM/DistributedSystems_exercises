namespace py calculator
namespace rs calculator

struct EvalResult {
    1: bool ok;
    2: double value;
    3: string error;
}

struct Operands {
    1: double op1;
    2: double op2;
}

// Servicio expuesto al usuario final
service CalculatorFrontend {
    EvalResult eval_expr(1: string expr);
}

// Servicio matemático interno
service CalculatorBackend {
    double add(1: Operands ops);
    double sub(1: Operands ops);
    double mul(1: Operands ops);
    double div(1: Operands ops);
    double pow(1: Operands ops);
    double sqr_root(1: double op);
    double log(1: double op);
    double sin(1: double op);
    double cos(1: double op);
    double tan(1: double op);
    
    // Nuevas operaciones
    double area_circle(1: double radius);
    double area_triangle(1: Operands base_height);
    double area_square(1: double side);
}
