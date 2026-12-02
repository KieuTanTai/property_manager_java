package com.example.shared.messaging;

import com.example.shared.interfaces.messaging.IRabbitMqMessageHandler;
import com.example.shared.messaging.options.RabbitMqExchangeOptions;
import com.example.shared.messaging.options.RabbitMqOptions;
import com.example.shared.messaging.options.RabbitMqQueueOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.listener.SimpleMessageListenerContainer;
import org.springframework.amqp.core.AcknowledgeMode;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.cache.annotation.EnableCaching;
import java.util.*;

@AutoConfiguration
@ConditionalOnProperty(prefix = "rabbitmq", name = "enabled", havingValue = "true")
@EnableCaching
@EnableConfigurationProperties(RabbitMqOptions.class)
public class SharedRabbitMqConfiguration {

    @Bean
    public ConnectionFactory sharedRabbitConnectionFactory(RabbitMqOptions options) {
        CachingConnectionFactory factory = new CachingConnectionFactory(options.getHostName(), options.getPort());
        factory.setUsername(System.getenv().getOrDefault("RABBITMQ_USERNAME", options.getUserName()));
        factory.setPassword(System.getenv().getOrDefault("RABBITMQ_PASSWORD", options.getPassword()));
        factory.setVirtualHost(options.getVirtualHost());
        factory.setConnectionNameStrategy(connection -> "SharedMessagingClient");
        return factory;
    }

    @Bean
    public RabbitAdmin sharedRabbitAdmin(ConnectionFactory sharedRabbitConnectionFactory) {
        return new RabbitAdmin(sharedRabbitConnectionFactory);
    }

    @Bean
    public RabbitTemplate sharedRabbitTemplate(ConnectionFactory sharedRabbitConnectionFactory) {
        return new RabbitTemplate(sharedRabbitConnectionFactory);
    }

    @Bean
    public Declarables sharedRabbitTopology(RabbitMqOptions options) {
        Map<String, Exchange> exchanges = new HashMap<>();
        for (RabbitMqExchangeOptions setting : options.getExchanges()) {
            Exchange exchange = switch (setting.getType().toLowerCase(Locale.ROOT)) {
                case "direct" ->
                    new DirectExchange(setting.getName(), setting.isDurable(), false);
                case "fanout" ->
                    new FanoutExchange(setting.getName(), setting.isDurable(), false);
                case "headers" ->
                    new HeadersExchange(setting.getName(), setting.isDurable(), false);
                default ->
                    new TopicExchange(setting.getName(), setting.isDurable(), false);
            };
            exchanges.put(setting.getName(), exchange);
        }
        List<Declarable> topology = new ArrayList<>(exchanges.values());
        for (RabbitMqQueueOptions queue : options.getQueues()) {
            Exchange exchange = exchanges.get(queue.getExchange());
            if (exchange == null) {
                throw new IllegalStateException("Queue '" + queue.getName() + "' references an unconfigured exchange.");
            }
            org.springframework.amqp.core.Queue declaredQueue = new org.springframework.amqp.core.Queue(queue.getName(), queue.isDurable(), false, false);
            topology.add(declaredQueue);
            for (String routingKey : queue.getRoutingKeys()) {
                topology.add(new Binding(queue.getName(), Binding.DestinationType.QUEUE,
                        queue.getExchange(), routingKey, null));
            }
        }
        return new Declarables(topology);
    }

    @Bean
    public SharedRabbitMqConsumers sharedRabbitMqConsumers(ConnectionFactory sharedRabbitConnectionFactory,
            RabbitMqOptions options, List<IRabbitMqMessageHandler> handlers) {
        return new SharedRabbitMqConsumers(sharedRabbitConnectionFactory, options, handlers);
    }

    public static final class SharedRabbitMqConsumers implements SmartLifecycle {

        private static final Logger log = LoggerFactory.getLogger(SharedRabbitMqConsumers.class);
        private final ConnectionFactory factory;
        private final RabbitMqOptions options;
        private final Map<String, IRabbitMqMessageHandler> handlers;
        private final List<SimpleMessageListenerContainer> containers = new ArrayList<>();
        private volatile boolean running;

        SharedRabbitMqConsumers(ConnectionFactory factory, RabbitMqOptions options, List<IRabbitMqMessageHandler> handlers) {
            this.factory = factory;
            this.options = options;
            this.handlers = new HashMap<>();
            handlers.forEach(handler -> this.handlers.put(handler.getQueueName(), handler));
        }

        @Override
        public synchronized void start() {
            if (running) {
                return;
            }
            for (RabbitMqQueueOptions queue : options.getQueues()) {
                IRabbitMqMessageHandler handler = handlers.get(queue.getName());
                if (handler == null) {
                    continue;
                }
                SimpleMessageListenerContainer container = new SimpleMessageListenerContainer(factory);
                container.setQueueNames(queue.getName());
                container.setAcknowledgeMode(AcknowledgeMode.MANUAL);
                container.setMessageListener((org.springframework.amqp.rabbit.listener.api.ChannelAwareMessageListener) (message, channel) -> {
                    long tag = message.getMessageProperties().getDeliveryTag();
                    try {
                        handler.handle(message.getBody());
                        channel.basicAck(tag, false);
                    } catch (Exception exception) {
                        log.error("RabbitMQ handler failed for queue {}", queue.getName(), exception);
                        channel.basicNack(tag, false, true);
                    }
                });
                container.start();
                containers.add(container);
            }
            running = true;
        }

        @Override
        public synchronized void stop() {
            containers.forEach(SimpleMessageListenerContainer::stop);
            containers.clear();
            running = false;
        }

        @Override
        public void stop(Runnable callback) {
            stop();
            callback.run();
        }

        @Override
        public boolean isRunning() {
            return running;
        }

        @Override
        public int getPhase() {
            return Integer.MAX_VALUE - 100;
        }
    }
}
