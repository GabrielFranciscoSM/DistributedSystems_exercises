task servidor_inout is
    entry entrar_norte;
    entry entrar_sur;
    entry salir;
end servidor_inout;

task body servidor_inout is
    CochePasando: bool;
begin
    loop
        select
            when not CochePasando =>
                accept entrar_norte do
                    CochePasando := True;
                end entrar_norte;
            or when not CochePasando =>
                accept entrar_sur do
                    CochePasando := True;
                end entrar_sur;
            or when CochePasando =>
                accept salir do
                    CochePasando := False;
                end salir;
    end loop;
end servidor_inout;