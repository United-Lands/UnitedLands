package org.unitedlands.unitedlands.commands.handlers.admin.towny;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.economy.classes.BankAccount;
import org.unitedlands.economy.classes.BankAccountHolder;
import org.unitedlands.economy.managers.BankAccountManager;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.unitedlands.UnitedLands;
import org.unitedlands.unitedlands.managers.IntegrationManager;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;
import org.unitedlands.utils.United;

@UnitedSubCommand(parent = CmdAdminTowny.class, name = "accounts", description = "Admin towny account reconciliation", usage = "/ula towny accounts [--residents | --orphans [--force]] [--apply]", requirePlugins = "Towny")
public class CmdAdminTownyAccounts implements UnitedCommandExecutor {

    private static final String APPLY_FLAG = "--apply";
    private static final String ORPHANS_FLAG = "--orphans";
    private static final String FORCE_FLAG = "--force";
    private static final String RESIDENTS_FLAG = "--residents";
    private static final List<String> FLAGS = List.of(APPLY_FLAG, ORPHANS_FLAG, FORCE_FLAG, RESIDENTS_FLAG);
    private static final DateTimeFormatter FILE_TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private enum OrphanStatus {
        PENDING_REVIEW, BALANCE, ZERO_BALANCE
    }

    private record Orphan(BankAccountHolder holder, OrphanStatus status, boolean playedBefore, boolean removed) {
    }

    private enum EntityType {
        NATION, TOWN, RESIDENT
    }

    private enum Status {
        OK, NAME_MATCH, MOVED, RESOLVED, CONFLICT, AMBIGUOUS, MISSING
    }

    private record Entity(EntityType type, UUID uuid, String name) {
    }

    private static final class Row {
        private final Entity entity;
        private final BankAccountHolder uuidHolder;
        private final List<BankAccountHolder> candidates;
        private final List<String> notes = new ArrayList<>();
        private Status status;
        private boolean shared;

        private Row(Entity entity, BankAccountHolder uuidHolder, List<BankAccountHolder> candidates) {
            this.entity = entity;
            this.uuidHolder = uuidHolder;
            this.candidates = candidates;
        }
    }

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        var used = Arrays.stream(args).limit(Math.max(0, args.length - 1)).map(a -> a.toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
        return FLAGS.stream().filter(f -> !used.contains(f)).toList();
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        var flags = Arrays.stream(args).map(a -> a.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
        if (flags.size() != args.length || !FLAGS.containsAll(flags)
                || (flags.contains(FORCE_FLAG) && !flags.contains(ORPHANS_FLAG))
                || (flags.contains(RESIDENTS_FLAG) && flags.contains(ORPHANS_FLAG))) {
            sendUsage(sender);
            return;
        }

        var bankAccountManager = BankAccountManager.instance();
        if (bankAccountManager == null) {
            United.messenger().send(sender, "admin.towny.accounts.no-economy");
            return;
        }

        var apply = flags.contains(APPLY_FLAG);

        var entities = collectEntities();
        var knownUuids = collectKnownUuids(entities);
        var holders = bankAccountManager.getBankAccountHolders();
        var holdersByName = indexHoldersByName(holders);

        List<Row> rows = new ArrayList<>();
        for (var entity : entities)
            rows.add(classify(entity, bankAccountManager, holdersByName, knownUuids));

        markSharedCandidates(rows);

        if (flags.contains(ORPHANS_FLAG)) {
            handleOrphans(sender, bankAccountManager, holders, knownUuids, rows, apply, flags.contains(FORCE_FLAG));
            return;
        }

        if (apply) {
            for (var row : rows)
                applyRow(row, bankAccountManager);
        }

        rows.sort(Comparator.comparing((Row r) -> r.entity.type())
                .thenComparing(r -> r.status)
                .thenComparing(r -> r.entity.name(), String.CASE_INSENSITIVE_ORDER));

        Map<Status, Integer> counts = new EnumMap<>(Status.class);
        for (var status : Status.values())
            counts.put(status, 0);
        for (var row : rows)
            counts.merge(row.status, 1, Integer::sum);

        var reportFile = writeReport(sender, "accounts", apply,
                reportLines(rows, flags.contains(RESIDENTS_FLAG)));
        if (reportFile == null)
            return;

        United.messenger().send(sender, "admin.towny.accounts.report", reportFile.getPath());
        United.messenger().send(sender, "admin.towny.accounts.summary",
                counts.get(Status.OK) + "",
                counts.get(Status.NAME_MATCH) + "",
                counts.get(Status.MOVED) + "",
                counts.get(Status.RESOLVED) + "",
                counts.get(Status.CONFLICT) + "",
                counts.get(Status.AMBIGUOUS) + "",
                counts.get(Status.MISSING) + "");
    }

    private void handleOrphans(CommandSender sender, BankAccountManager bankAccountManager,
            Collection<BankAccountHolder> holders, Set<UUID> knownUuids, List<Row> rows, boolean apply,
            boolean force) {

        Set<UUID> pendingUuids = new HashSet<>();
        for (var row : rows) {
            for (var candidate : row.candidates)
                pendingUuids.add(candidate.getUuid());
        }

        List<Orphan> orphans = new ArrayList<>();
        for (var holder : holders) {
            if (knownUuids.contains(holder.getUuid()))
                continue;

            OrphanStatus status;
            if (pendingUuids.contains(holder.getUuid()))
                status = OrphanStatus.PENDING_REVIEW;
            else if (hasNonZeroBalance(holder))
                status = OrphanStatus.BALANCE;
            else
                status = OrphanStatus.ZERO_BALANCE;

            var playedBefore = Bukkit.getOfflinePlayer(holder.getUuid()).hasPlayedBefore();

            var remove = apply && (status == OrphanStatus.ZERO_BALANCE || (status == OrphanStatus.BALANCE && force));
            if (remove) {
                if (status == OrphanStatus.BALANCE)
                    United.logger().warning("Removing orphaned bank account holder " + holder.getName() + " ("
                            + holder.getUuid() + ") with balances: " + formatBalances(holder));
                bankAccountManager.remove(holder.getUuid());
            }

            orphans.add(new Orphan(holder, status, playedBefore, remove));
        }

        orphans.sort(Comparator.comparing(Orphan::status)
                .thenComparing(o -> o.holder().getName() == null ? "" : o.holder().getName(),
                        String.CASE_INSENSITIVE_ORDER));

        List<String> lines = new ArrayList<>();
        lines.add(String.join(",", "uuid", "name", "status", "played_before", "removed", "balances", "total"));
        for (var orphan : orphans) {
            var holder = orphan.holder();
            lines.add(csvLine(holder.getUuid().toString(), holder.getName(), orphan.status().name(),
                    String.valueOf(orphan.playedBefore()), String.valueOf(orphan.removed()),
                    formatBalances(holder), totalBalance(holder).toPlainString()));
        }

        var reportFile = writeReport(sender, "orphans", apply, lines);
        if (reportFile == null)
            return;

        Map<OrphanStatus, Integer> counts = new EnumMap<>(OrphanStatus.class);
        for (var status : OrphanStatus.values())
            counts.put(status, 0);
        for (var orphan : orphans)
            counts.merge(orphan.status(), 1, Integer::sum);
        var removed = orphans.stream().filter(Orphan::removed).count();

        United.messenger().send(sender, "admin.towny.accounts.report", reportFile.getPath());
        United.messenger().send(sender, "admin.towny.accounts.orphan-summary",
                counts.get(OrphanStatus.PENDING_REVIEW) + "",
                counts.get(OrphanStatus.BALANCE) + "",
                counts.get(OrphanStatus.ZERO_BALANCE) + "",
                removed + "");
    }

    private List<Entity> collectEntities() {
        var towny = IntegrationManager.instance().getTownyProvider();
        List<Entity> entities = new ArrayList<>();
        for (var nation : towny.getNations())
            entities.add(new Entity(EntityType.NATION, nation.getUUID(), nation.getName()));
        for (var town : towny.getTowns())
            entities.add(new Entity(EntityType.TOWN, town.getUUID(), town.getName()));
        for (var resident : towny.getResidents())
            entities.add(new Entity(EntityType.RESIDENT, resident.getUUID(), resident.getName()));
        return entities;
    }

    private Set<UUID> collectKnownUuids(List<Entity> entities) {
        Set<UUID> known = new HashSet<>();
        for (var entity : entities)
            known.add(entity.uuid());

        var dataManager = UnitedLandsDataManager.instance();
        for (var citizen : dataManager.getCitizens())
            known.add(citizen.getUuid());
        for (var settlement : dataManager.getSettlements())
            known.add(settlement.getUuid());
        for (var country : dataManager.getCountries())
            known.add(country.getUuid());

        return known;
    }

    private Map<String, List<BankAccountHolder>> indexHoldersByName(Iterable<BankAccountHolder> holders) {
        Map<String, List<BankAccountHolder>> index = new HashMap<>();
        for (var holder : holders) {
            if (holder.getName() == null)
                continue;
            index.computeIfAbsent(holder.getName().toLowerCase(Locale.ROOT), k -> new ArrayList<>()).add(holder);
        }
        return index;
    }

    private List<String> candidateNames(Entity entity) {
        return switch (entity.type()) {
            case TOWN -> List.of(entity.name(), "town-" + entity.name());
            case NATION -> List.of(entity.name(), "nation-" + entity.name());
            case RESIDENT -> List.of(entity.name());
        };
    }

    private Row classify(Entity entity, BankAccountManager bankAccountManager,
            Map<String, List<BankAccountHolder>> holdersByName, Set<UUID> knownUuids) {

        var uuidHolder = bankAccountManager.getBankAccountHolder(entity.uuid());

        Set<BankAccountHolder> orphans = new LinkedHashSet<>();
        Set<BankAccountHolder> knownNamesakes = new LinkedHashSet<>();
        for (var name : candidateNames(entity)) {
            for (var holder : holdersByName.getOrDefault(name.toLowerCase(Locale.ROOT), List.of())) {
                if (holder.getUuid().equals(entity.uuid()))
                    continue;
                if (knownUuids.contains(holder.getUuid()))
                    knownNamesakes.add(holder);
                else if (entity.type() != EntityType.RESIDENT || hasNonZeroBalance(holder))
                    orphans.add(holder);
            }
        }

        var row = new Row(entity, uuidHolder, new ArrayList<>(orphans));

        if (uuidHolder != null)
            row.status = orphans.isEmpty() ? Status.OK : Status.CONFLICT;
        else if (orphans.size() == 1)
            row.status = Status.NAME_MATCH;
        else if (orphans.size() > 1)
            row.status = Status.AMBIGUOUS;
        else
            row.status = Status.MISSING;

        if (row.status != Status.OK) {
            for (var namesake : knownNamesakes)
                row.notes.add("name also used by known holder " + namesake.getUuid());
        }

        return row;
    }

    private void markSharedCandidates(List<Row> rows) {
        Map<UUID, List<Row>> claims = new HashMap<>();
        for (var row : rows) {
            for (var candidate : row.candidates)
                claims.computeIfAbsent(candidate.getUuid(), k -> new ArrayList<>()).add(row);
        }

        for (var entry : claims.entrySet()) {
            var claimants = entry.getValue();
            if (claimants.size() < 2)
                continue;

            for (var row : claimants) {
                var others = claimants.stream()
                        .filter(r -> r != row)
                        .map(r -> r.entity.type() + " " + r.entity.name())
                        .collect(Collectors.joining(", "));
                row.notes.add("holder " + entry.getKey() + " also matched by " + others);
                row.shared = true;
                if (row.status == Status.NAME_MATCH)
                    row.status = Status.AMBIGUOUS;
            }
        }
    }

    private void applyRow(Row row, BankAccountManager bankAccountManager) {
        if (row.status == Status.CONFLICT) {
            resolveConflict(row, bankAccountManager);
            return;
        }

        if (row.status != Status.NAME_MATCH)
            return;

        if (row.entity.type() == EntityType.RESIDENT) {
            row.notes.add("resident name matches are never applied automatically");
            return;
        }

        moveAccounts(row.candidates.get(0), row.entity, bankAccountManager);
        row.status = Status.MOVED;
    }

    private void resolveConflict(Row row, BankAccountManager bankAccountManager) {
        if (row.shared) {
            row.notes.add("not resolved automatically because a matched holder is shared with another entity");
            return;
        }

        if (row.candidates.stream().noneMatch(this::hasNonZeroBalance)) {
            for (var candidate : row.candidates) {
                bankAccountManager.remove(candidate.getUuid());
                United.logger().info("Removed zero balance holder " + candidate.getName() + " ("
                        + candidate.getUuid() + ") conflicting with " + row.entity.type() + " " + row.entity.name()
                        + " (" + row.entity.uuid() + ").");
            }
            row.notes.add("removed zero balance name match");
            row.status = Status.RESOLVED;
            return;
        }

        if (hasNonZeroBalance(row.uuidHolder)) {
            row.notes.add("both holders have a balance");
            return;
        }

        if (row.entity.type() == EntityType.RESIDENT) {
            row.notes.add("resident name matches are never applied automatically");
            return;
        }

        if (row.candidates.size() > 1) {
            row.notes.add("more than one name match has a balance");
            return;
        }

        moveAccounts(row.candidates.get(0), row.entity, bankAccountManager);
        row.notes.add("uuid holder had a zero balance");
        row.status = Status.MOVED;
    }

    private void moveAccounts(BankAccountHolder orphan, Entity entity, BankAccountManager bankAccountManager) {
        bankAccountManager.createBankAccountHolder(entity.uuid(), entity.name());
        for (var account : List.copyOf(orphan.getAccounts())) {
            bankAccountManager.deposit(entity.uuid(), entity.name(), account.getBalance(), account.getWorldName(),
                    account.getCurrencyKey());
        }
        bankAccountManager.remove(orphan.getUuid());

        United.logger().warning("Moved bank accounts of " + orphan.getName() + " (" + orphan.getUuid() + ") to "
                + entity.type() + " " + entity.name() + " (" + entity.uuid() + "): " + formatBalances(orphan));
    }

    private boolean hasNonZeroBalance(BankAccountHolder holder) {
        return holder.getAccounts().stream().anyMatch(a -> a.getBalance().signum() != 0);
    }

    private String formatBalances(BankAccountHolder holder) {
        if (holder == null)
            return "";
        return holder.getAccounts().stream()
                .sorted(Comparator.comparing(BankAccount::getWorldName).thenComparing(BankAccount::getCurrencyKey))
                .map(a -> a.getWorldName() + "/" + a.getCurrencyKey() + "=" + a.getBalance().toPlainString())
                .collect(Collectors.joining("; "));
    }

    private BigDecimal totalBalance(BankAccountHolder holder) {
        if (holder == null)
            return BigDecimal.ZERO;
        return holder.getAccounts().stream().map(BankAccount::getBalance).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean isReported(Row row, boolean includeResidents) {
        if (includeResidents || row.entity.type() != EntityType.RESIDENT)
            return true;
        return row.status != Status.OK && row.status != Status.MISSING;
    }

    private File writeReport(CommandSender sender, String prefix, boolean apply, List<String> lines) {
        var folder = new File(UnitedLands.instance().getDataFolder(), "import");
        var file = new File(folder, prefix + "-" + LocalDateTime.now().format(FILE_TIMESTAMP)
                + (apply ? "-applied" : "") + ".csv");

        try {
            Files.createDirectories(folder.toPath());
            Files.write(file.toPath(), lines, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            United.logger().error("Could not write account report: " + ex.getMessage());
            United.messenger().send(sender, "admin.towny.accounts.error", ex.getMessage());
            return null;
        }

        return file;
    }

    private List<String> reportLines(List<Row> rows, boolean includeResidents) {
        List<String> lines = new ArrayList<>();
        lines.add(String.join(",", "type", "uuid", "name", "status", "uuid_balances", "match_uuid", "match_name",
                "match_balances", "match_total", "notes"));

        for (var row : rows) {
            if (!isReported(row, includeResidents))
                continue;

            var entity = row.entity;
            var uuidBalances = formatBalances(row.uuidHolder);
            var notes = String.join(" | ", row.notes);

            if (row.candidates.isEmpty()) {
                lines.add(csvLine(entity.type().name(), entity.uuid().toString(), entity.name(), row.status.name(),
                        uuidBalances, "", "", "", "", notes));
                continue;
            }

            for (var candidate : row.candidates) {
                lines.add(csvLine(entity.type().name(), entity.uuid().toString(), entity.name(), row.status.name(),
                        uuidBalances, candidate.getUuid().toString(), candidate.getName(),
                        formatBalances(candidate), totalBalance(candidate).toPlainString(), notes));
            }
        }

        return lines;
    }

    private String csvLine(String... fields) {
        List<String> escaped = new ArrayList<>(fields.length);
        for (var field : fields) {
            var value = field == null ? "" : field;
            if (value.contains(",") || value.contains("\"") || value.contains("\n"))
                value = "\"" + value.replace("\"", "\"\"") + "\"";
            escaped.add(value);
        }
        return String.join(",", escaped);
    }

}
