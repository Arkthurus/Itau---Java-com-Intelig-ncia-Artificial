package testflow.TestFlow.http.auth.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping
public class authController {
    @GetMapping
    public String auth(@AuthenticationPrincipal UserDetails user){
        return  "Hello World" + user.getUsername() ;
    }

    @GetMapping("/tester")
    @PreAuthorize("hasRole('QA_TESTER')")
    public String testerEndpoint(){
        return "Hello Tester";
    }

    @GetMapping("/supervisor")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public String supervisorEndpoint(){
        return "Hello Supervisor";
    }


}
