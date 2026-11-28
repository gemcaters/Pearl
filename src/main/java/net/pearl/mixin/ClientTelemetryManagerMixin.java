package net.pearl.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.telemetry.ClientTelemetryManager;
import net.minecraft.client.telemetry.TelemetryEventSender;
import net.pearl.ClientSettings;

@Mixin(ClientTelemetryManager.class)
public class ClientTelemetryManagerMixin {

    // Every telemetry event goes through the sender created here.
    // Returning the DISABLED sender turns all of them into no-ops.
    @Inject(method = "createEventSender", at = @At("HEAD"), cancellable = true)
    private void pearl$disableTelemetry(CallbackInfoReturnable<TelemetryEventSender> cir) {
        if (ClientSettings.noTelemetry) {
            cir.setReturnValue(TelemetryEventSender.DISABLED);
        }
    }
}
