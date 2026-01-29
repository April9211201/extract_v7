package com.demo.extract.controller;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.filter.CharacterEncodingFilter;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Configuration
@EnableWebMvc
public class WebConfig implements WebMvcConfigurer {

    // 配置字符编码过滤器，强制所有请求和响应使用UTF-8编码
    @Bean
    public FilterRegistrationBean<CharacterEncodingFilter> customCharacterEncodingFilter() {
        FilterRegistrationBean<CharacterEncodingFilter> registrationBean = new FilterRegistrationBean<>();
        CharacterEncodingFilter filter = new CharacterEncodingFilter();
        filter.setEncoding(StandardCharsets.UTF_8.name());
        filter.setForceEncoding(true); // 强制覆盖请求和响应的编码
        registrationBean.setFilter(filter);
        registrationBean.addUrlPatterns("/*"); // 应用到所有URL
        return registrationBean;
    }

    // 配置字符串消息转换器为UTF-8编码
    @Bean
    public StringHttpMessageConverter stringHttpMessageConverter() {
        return new StringHttpMessageConverter(StandardCharsets.UTF_8);
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // 允许所有来源的跨域请求
        registry.addMapping("/api/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 使用classpath方式配置静态资源，确保编码正确
        registry.addResourceHandler("/frontend/**")
                .addResourceLocations("file:d:/work/demo/src/main/java/com/demo/extract/frontend/")
                .setCachePeriod(0);
        
        // 配置默认的静态资源路径，指向index.html
        registry.addResourceHandler("/")
                .addResourceLocations("file:d:/work/demo/src/main/java/com/demo/extract/frontend/index.html")
                .setCachePeriod(0);
        
        // 添加Swagger资源路径（如果需要）
        registry.addResourceHandler("/swagger-ui/**")
                .addResourceLocations("classpath:/META-INF/resources/webjars/springfox-swagger-ui/");
    }
    
    // 配置所有消息转换器使用UTF-8编码
    @Override
    public void configureMessageConverters(List<HttpMessageConverter<?>> converters) {
        // 配置String转换器
        StringHttpMessageConverter stringConverter = new StringHttpMessageConverter(StandardCharsets.UTF_8);
        stringConverter.setWriteAcceptCharset(true);
        
        // 配置JSON转换器
        MappingJackson2HttpMessageConverter jsonConverter = new MappingJackson2HttpMessageConverter();
        jsonConverter.setDefaultCharset(StandardCharsets.UTF_8);
        
        // 添加转换器到列表中
        converters.add(stringConverter);
        converters.add(jsonConverter);
    }
    
    // 配置内容协商策略
    @Override
    public void configureContentNegotiation(org.springframework.web.servlet.config.annotation.ContentNegotiationConfigurer configurer) {
        configurer.favorPathExtension(false)
                 .favorParameter(false)
                 .ignoreAcceptHeader(false)
                 .useJaf(false);
    }
}