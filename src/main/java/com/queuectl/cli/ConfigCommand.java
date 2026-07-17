package com.queuectl.cli;

import com.queuectl.config.ConfigService;
import com.queuectl.entity.ConfigEntity;
import org.springframework.stereotype.Component;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;

import java.util.List;

@Component
@Command(name = "config", description = "Get or set configuration values", mixinStandardHelpOptions = true,
        subcommands = {ConfigCommand.GetSubCommand.class, ConfigCommand.SetSubCommand.class})
public class ConfigCommand implements Runnable {

    @Override
    public void run() {
        System.out.println("Usage: queuectl config [get|set]");
    }

    @Component
    @Command(name = "get", description = "Get config value(s)", mixinStandardHelpOptions = true)
    public static class GetSubCommand implements Runnable {

        private final ConfigService configService;

        @Parameters(paramLabel = "KEY", arity = "0..1", description = "Config key (omit to list all)")
        private String key;

        public GetSubCommand(ConfigService configService) {
            this.configService = configService;
        }

        @Override
        public void run() {
            if (key == null) {
                List<ConfigEntity> all = configService.getAll();
                System.out.printf("%-15s  %s%n", "KEY", "VALUE");
                for (ConfigEntity c : all) {
                    System.out.printf("%-15s  %s%n", c.getKey(), c.getValue());
                }
            } else {
                String value = configService.get(key);
                if (value == null) {
                    System.err.println("Key not found: " + key);
                } else {
                    System.out.println(key + " = " + value);
                }
            }
        }
    }

    @Component
    @Command(name = "set", description = "Set config value", mixinStandardHelpOptions = true)
    public static class SetSubCommand implements Runnable {

        private final ConfigService configService;

        @Parameters(paramLabel = "KEY", description = "Config key", arity = "1")
        private String key;

        @Parameters(paramLabel = "VALUE", description = "Config value", arity = "1")
        private String value;

        public SetSubCommand(ConfigService configService) {
            this.configService = configService;
        }

        @Override
        public void run() {
            configService.set(key, value);
            System.out.println("Set " + key + " = " + value);
        }
    }
}
