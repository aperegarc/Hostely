package com.platform.leads;

import com.platform.common.api.DomainException;
import com.platform.distributors.Distributor;
import com.platform.distributors.DistributorService;
import com.platform.leads.dto.AddMailingGroupMembersRequest;
import com.platform.leads.dto.ConnectedClientResponse;
import com.platform.leads.dto.MailingGroupResponse;
import com.platform.leads.dto.UpsertMailingGroupRequest;
import com.platform.matching.Match;
import com.platform.matching.MatchRepository;
import com.platform.matching.MatchStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class MailingGroupService {

    static final int MAX_GROUPS = 50;
    static final int MAX_MEMBERS = 200;

    private final DistributorService distributorService;
    private final MailingGroupRepository mailingGroupRepository;
    private final MatchRepository matchRepository;

    public MailingGroupService(
            DistributorService distributorService,
            MailingGroupRepository mailingGroupRepository,
            MatchRepository matchRepository
    ) {
        this.distributorService = distributorService;
        this.mailingGroupRepository = mailingGroupRepository;
        this.matchRepository = matchRepository;
    }

    @Transactional(readOnly = true)
    public List<MailingGroupResponse> list(UUID userId) {
        Distributor distributor = distributorService.requireMine(userId);
        return mailingGroupRepository.findWithMembersByDistributor(distributor).stream()
                .sorted(Comparator.comparing(MailingGroup::getName, String.CASE_INSENSITIVE_ORDER))
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public MailingGroupResponse create(UUID userId, UpsertMailingGroupRequest request) {
        Distributor distributor = distributorService.requireMine(userId);
        String name = request.name().trim();
        if (mailingGroupRepository.findByDistributorOrderByNameAsc(distributor).size() >= MAX_GROUPS) {
            throw DomainException.unprocessable("TOO_MANY_GROUPS", "You can create at most " + MAX_GROUPS + " mailing groups");
        }
        if (mailingGroupRepository.existsByDistributorAndNameIgnoreCase(distributor, name)) {
            throw DomainException.conflict("A group with that name already exists");
        }
        MailingGroup group = new MailingGroup();
        group.setDistributor(distributor);
        group.setName(name);
        return toResponse(mailingGroupRepository.save(group));
    }

    @Transactional
    public MailingGroupResponse rename(UUID userId, UUID groupId, UpsertMailingGroupRequest request) {
        Distributor distributor = distributorService.requireMine(userId);
        MailingGroup group = requireGroup(distributor, groupId);
        String name = request.name().trim();
        if (mailingGroupRepository.existsByDistributorAndNameIgnoreCaseAndIdNot(distributor, name, groupId)) {
            throw DomainException.conflict("A group with that name already exists");
        }
        group.setName(name);
        return toResponse(group);
    }

    @Transactional
    public void delete(UUID userId, UUID groupId) {
        Distributor distributor = distributorService.requireMine(userId);
        MailingGroup group = requireGroup(distributor, groupId);
        mailingGroupRepository.delete(group);
    }

    @Transactional
    public MailingGroupResponse addMembers(UUID userId, UUID groupId, AddMailingGroupMembersRequest request) {
        Distributor distributor = distributorService.requireMine(userId);
        MailingGroup group = requireGroup(distributor, groupId);
        List<Match> matches = matchRepository.findWithHostelryByDistributorAndIdIn(distributor, request.matchIds());
        if (matches.size() != request.matchIds().stream().distinct().count()) {
            throw DomainException.badRequest("One or more businesses do not belong to this distributor");
        }
        for (Match match : matches) {
            if (match.getStatus() != MatchStatus.UNLOCKED && match.getStatus() != MatchStatus.CONTACTED) {
                throw DomainException.unprocessable(
                        "CONNECTION_NOT_ACCEPTED",
                        "Only connected businesses can join a mailing group"
                );
            }
            group.getMembers().add(match);
        }
        if (group.getMembers().size() > MAX_MEMBERS) {
            throw DomainException.unprocessable(
                    "TOO_MANY_MEMBERS",
                    "A mailing group can have at most " + MAX_MEMBERS + " businesses"
            );
        }
        return toResponse(group);
    }

    @Transactional
    public MailingGroupResponse removeMember(UUID userId, UUID groupId, UUID matchId) {
        Distributor distributor = distributorService.requireMine(userId);
        MailingGroup group = requireGroup(distributor, groupId);
        group.getMembers().removeIf(match -> match.getId().equals(matchId));
        return toResponse(group);
    }

    private MailingGroup requireGroup(Distributor distributor, UUID groupId) {
        return mailingGroupRepository.findWithMembersByIdAndDistributor(groupId, distributor)
                .orElseThrow(() -> DomainException.notFound("Mailing group not found"));
    }

    private MailingGroupResponse toResponse(MailingGroup group) {
        List<ConnectedClientResponse> members = group.getMembers().stream()
                .map(ConnectedClientResponse::from)
                .sorted(Comparator.comparing(ConnectedClientResponse::tradeName, String.CASE_INSENSITIVE_ORDER))
                .toList();
        return new MailingGroupResponse(group.getId(), group.getName(), members.size(), members);
    }
}
