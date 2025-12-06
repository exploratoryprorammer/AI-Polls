package onetoone.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.view.RedirectView;

@Controller
public class SwaggerRedirectController {

    @GetMapping("/swagger-ui.html")
    public RedirectView redirectSwaggerUiHtml() {
        return new RedirectView("/swagger-ui/index.html");
    }

    @GetMapping("/api-docs")
    public RedirectView redirectApiDocs() {
        return new RedirectView("/v3/api-docs");
    }
}
