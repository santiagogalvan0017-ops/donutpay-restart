package com.example.donutpay;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.text.Text;

/**
 * The mod's starting point. Minecraft runs onInitializeClient() when the game loads.
 *
 * What it does:
 *  1. Listens to server messages.
 *  2. If a message is "<Name> paid you $X", it logs it, plays sounds and shows the visual.
 *
 * Commands:
 *  /donutpay test <amount>   -> preview a visual, e.g. /donutpay test 1.5m   or   /donutpay test 1b
 *  /donutpay total           -> shows how much you've received in total
 */
public class DonutPayClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        PaymentLog.load();
        PaymentOverlay.init();

        // Run scheduled sounds every tick
        ClientTickEvents.END_CLIENT_TICK.register(client -> PaymentSounds.tick());

        // Server/system messages (this is where payment messages arrive).
        // We deliberately do NOT listen to player chat, so other players can't fake a payment.
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) return; // ignore action bar text
            handleMessage(message.getString());
        });

        registerCommands();
    }

    private void handleMessage(String text) {
        PaymentParser.Payment payment = PaymentParser.parse(text);
        if (payment == null) return;

        PaymentLog.record(payment);

        Tier tier = Tier.fromAmount(payment.amount());
        if (tier == Tier.NONE) return; // under $1M: no visual, no sound

        PaymentOverlay.show(payment, tier);
        PaymentSounds.play(tier);
    }

    private void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("donutpay")

                        .then(ClientCommandManager.literal("test")
                                .then(ClientCommandManager.argument("amount", StringArgumentType.word())
                                        .executes(ctx -> {
                                            String input = StringArgumentType.getString(ctx, "amount");
                                            double amount = PaymentParser.parseAmount(input);
                                            if (amount < 0) {
                                                ctx.getSource().sendFeedback(Text.literal(
                                                        "Couldn't read that amount. Try: 1.5m, 20m, 300m or 1b"));
                                                return 0;
                                            }
                                            Tier tier = Tier.fromAmount(amount);
                                            if (tier == Tier.NONE) {
                                                ctx.getSource().sendFeedback(Text.literal(
                                                        "Under $1M has no visual. Try 1m or higher."));
                                                return 0;
                                            }
                                            // test payments are NOT saved to your log
                                            PaymentOverlay.show(new PaymentParser.Payment("TestPlayer", amount), tier);
                                            PaymentSounds.play(tier);
                                            return 1;
                                        })))

                        .then(ClientCommandManager.literal("total")
                                .executes(ctx -> {
                                    ctx.getSource().sendFeedback(Text.literal(
                                            "Received $" + PaymentParser.format(PaymentLog.getTotalReceived())
                                                    + " across " + PaymentLog.getPaymentCount() + " payments."));
                                    return 1;
                                }))));
    }
}
