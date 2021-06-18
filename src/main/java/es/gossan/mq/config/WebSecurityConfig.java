package es.gossan.mq.config;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.BeanIds;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import es.gossan.common.utils.security.GosPermisosEnum;
import es.gossan.mq.app.sec.service.GossanUserDetailsService;
import es.gossan.mq.config.sec.AuthenticationTokenFilter;
import es.gossan.mq.config.sec.UnAuthenticationEntryPoint;

@Configuration
@EnableWebSecurity
public class WebSecurityConfig extends WebSecurityConfigurerAdapter {

    @Autowired
    private DataSource securityDataSource;

    @Autowired
    private UnAuthenticationEntryPoint unauthorizedHandler;

    @Override
    protected void configure(HttpSecurity http) throws Exception {

        http.antMatcher("/**").cors().disable().csrf().disable()
                // don't create session
                .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS)

                .and().exceptionHandling().authenticationEntryPoint(unauthorizedHandler).accessDeniedPage("/403")

                .and().authorizeRequests()

                // error pages
                .antMatchers("/403").permitAll()

                .antMatchers("/401").permitAll()

                .antMatchers("/error").permitAll()

                // info
                .antMatchers("/").permitAll()

                .antMatchers("/version").permitAll()
                // .hasAuthority(GosPermisosEnum.GOSSSAN_MQ.name())

                // app url
                .antMatchers(HttpMethod.POST, "/api/login").permitAll()

                .antMatchers("/api/**").hasAuthority(GosPermisosEnum.GOSSAN_MQ.name())

                .anyRequest().authenticated();

        // Custom JWT based security filter
        http.addFilterBefore(authenticationTokenFilterBean(), UsernamePasswordAuthenticationFilter.class).headers().cacheControl();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationTokenFilter authenticationTokenFilterBean() throws Exception {
        return new AuthenticationTokenFilter();
    }

    @Bean(name = BeanIds.AUTHENTICATION_MANAGER)
    @Override
    public AuthenticationManager authenticationManagerBean() throws Exception {
        return super.authenticationManagerBean();
    }

    @Bean(name = BeanIds.USER_DETAILS_SERVICE)
    @Autowired
    public UserDetailsService configureGlobal(AuthenticationManagerBuilder auth) throws Exception {
        return new GossanUserDetailsService(securityDataSource, passwordEncoder());
    }

}