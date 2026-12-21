package cn.veshu.template.config;

import com.alibaba.ttl.TtlRunnable;
import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.Map;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 异步线程池。默认传递 traceId 与 TransmittableThreadLocal 上下文。
 *
 * <p>使用方式：{@code @Async("asyncExecutor")}。拒绝策略为调用方执行，避免任务丢失。</p>
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    public static final String EXECUTOR_NAME = "asyncExecutor";

    @Bean(name = EXECUTOR_NAME)
    public ThreadPoolTaskExecutor asyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(16);
        executor.setQueueCapacity(200);
        executor.setKeepAliveSeconds(60);
        executor.setThreadNamePrefix("async-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setTaskDecorator(runnable -> {
            Map<String, String> contextMap = MDC.getCopyOfContextMap();
            return TtlRunnable.get(() -> {
                if (contextMap != null) {
                    MDC.setContextMap(contextMap);
                }
                try {
                    runnable.run();
                } finally {
                    MDC.clear();
                }
            });
        });
        executor.initialize();
        return executor;
    }
}
