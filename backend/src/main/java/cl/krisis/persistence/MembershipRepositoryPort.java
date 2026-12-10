package cl.krisis.persistence;

import cl.krisis.model.KrisisModels.*;
import java.util.List;

/** Membership boundary, including calls into the Oracle PL/SQL package in Oracle mode. */
public interface MembershipRepositoryPort {
    List<MembershipPlanDto> getPlans();
    MembershipDto getMembership(String userId);
    MembershipDto activateMembership(String userId, String planCode);
    MembershipReportDto getMembershipReport();
    ActiveUsersMetricDto getActiveUsersMetric();
}
