package com.mall.common.interceptors;
import cn.hutool.core.util.StrUtil;
import com.mall.common.utils.UserContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

// 注意：此类需要在Spring MVC配置类中注册（如MvcConfig）才能生效
public class UserInfoInterceptors implements HandlerInterceptor {
    // 实现HandlerInterceptor接口，成为一个Spring MVC拦截器
    // 拦截器可在请求处理的不同阶段执行自定义逻辑

    /**
     * 请求处理前执行的方法
     * 在Controller方法执行之前被调用
     * @param request HTTP请求对象，可获取请求头、参数等信息
     * @param response HTTP响应对象，可设置响应信息
     * @param handler 目标处理器对象（通常是Controller中的方法）
     * @return true表示继续执行后续流程（如Controller方法），false表示中断流程
     * @throws Exception 处理过程中可能抛出的异常
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 从请求头中获取名为"user-info"的信息（通常是用户ID）
        String userInfo = request.getHeader("user-info");

        // 使用Hutool的StrUtil工具类判断字符串是否不为空且不是空白字符
        if(StrUtil.isNotBlank(userInfo)){
            // 将获取到的用户信息（字符串）转换为Long类型，并存储到UserContext中
            // 这样在后续的业务处理中（如Service层）可以通过UserContext获取当前用户信息
            UserContext.setUser(Long.valueOf(userInfo));
        }
        // 返回true，允许请求继续传递到Controller
        return true;
    }

    /**
     * 请求完成后执行的方法
     * 在视图渲染完成后、整个请求结束前被调用，常用于资源清理
     * @param request HTTP请求对象
     * @param response HTTP响应对象
     * @param handler 目标处理器对象
     * @param ex 处理过程中抛出的异常（如果有）
     * @throws Exception 处理过程中可能抛出的异常
     */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        // 清除UserContext中存储的当前用户信息
        // 防止在多线程环境下（如Tomcat线程池）用户信息发生混乱
        UserContext.removeUser();
    }
}