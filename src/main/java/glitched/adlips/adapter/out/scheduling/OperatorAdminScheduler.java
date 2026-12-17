package glitched.adlips.adapter.out.scheduling;

import glitched.adlips.application.user.admin.usecase.ProvisionOperatorAdminsUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OperatorAdminScheduler {

    private static final Logger log = LoggerFactory.getLogger(OperatorAdminScheduler.class);

    private final ProvisionOperatorAdminsUseCase useCase;
    private final DeploymentSchedulerGate gate;

    public OperatorAdminScheduler(ProvisionOperatorAdminsUseCase useCase, DeploymentSchedulerGate gate) {
        this.useCase = useCase;
        this.gate = gate;
    }

    @Scheduled(
            fixedDelayString = "${app.admin.operator-sync-interval:PT1M}",
            initialDelayString = "${app.admin.operator-sync-initial-delay:PT5S}"
    )
    public void provision() {
        gate.run(3, this::run);
    }

    private void run() {
        int count = useCase.execute();
        if (count > 0) {
            log.info("운영자 어드민 지정: {}명", count);
        }
    }
}
