package com.example.educontrol;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {
    @GetMapping({"/alunos", "/presenca", "/alimentacao", "/refeicao-rapida", "/consumo",
            "/relatorios", "/exportar", "/importar", "/admin/usuarios", "/configuracoes"})
    public String applicationPage() {
        return "forward:/index.html";
    }
}
