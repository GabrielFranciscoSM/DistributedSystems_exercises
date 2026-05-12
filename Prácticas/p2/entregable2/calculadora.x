struct eval_result {
    int ok;
    float value;
    string error<256>;
};

program CALC_PROG {
    version CALC_VERS {
        eval_result EVAL_EXPR(string) = 1;
    } = 1;
} = 0x20000020;
