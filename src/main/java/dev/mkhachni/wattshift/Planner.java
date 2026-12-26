package dev.mkhachni.wattshift;

import java.util.*;

/** Un seul serveur. Les tâches utilisent des intervalles [début, fin[. */
public final class Planner {
    public record Job(String name, int hours, int watts, int earliest, int deadline) {}
    public record Request(List<Integer> intensity, List<Job> jobs) {}
    public record Slot(String name, int start, int end, long milligrams) {}
    public record Schedule(List<Slot> slots, long milligrams) {}
    public record Comparison(Schedule early, Schedule optimized) {}

    private final List<Job> jobs;
    private final int[] prefix;
    private final int all;

    private Planner(Request request) {
        var grid = request.intensity();
        jobs = request.jobs();
        if (grid == null || grid.isEmpty() || grid.size() > 48 || jobs == null
                || jobs.isEmpty() || jobs.size() > 10) {
            throw new IllegalArgumentException("Prévoyez 1 à 48 heures et 1 à 10 tâches.");
        }
        prefix = new int[grid.size() + 1];
        for (int i = 0; i < grid.size(); i++) {
            Integer value = grid.get(i);
            if (value == null || value < 0 || value > 5000)
                throw new IllegalArgumentException("Intensité attendue entre 0 et 5 000 g/kWh.");
            prefix[i + 1] = prefix[i] + value;
        }
        var names = new HashSet<String>();
        for (var j : jobs) {
            if (j == null || j.name == null || j.name.isBlank() || j.name.length() > 48
                    || !names.add(j.name.strip()) || j.watts < 1 || j.watts > 1_000_000
                    || j.earliest < 0 || j.hours < 1 || j.deadline > grid.size()
                    || j.deadline < 1 || j.hours > j.deadline - j.earliest) {
                throw new IllegalArgumentException("Vérifiez les noms uniques, puissances, durées et échéances.");
            }
        }
        all = (1 << jobs.size()) - 1;
    }

    public static Comparison compare(Request request) {
        Planner planner = new Planner(request);
        return new Comparison(planner.solve(false), planner.solve(true));
    }

    // dp[t][mask] : meilleur coût restant à partir de t pour les tâches non exécutées.
    private Schedule solve(boolean carbon) {
        int horizon = prefix.length - 1;
        long[][] dp = new long[horizon + 1][all + 1];
        int[][] choice = new int[horizon][all + 1];
        final long infinity = Long.MAX_VALUE / 2;
        Arrays.fill(dp[horizon], infinity);
        dp[horizon][all] = 0;
        for (int t = horizon - 1; t >= 0; t--) {
            for (int mask = 0; mask < all; mask++) {
                long best = infinity;
                int next = -1;
                for (int i = 0; i < jobs.size(); i++) {
                    Job j = jobs.get(i);
                    int bit = 1 << i;
                    int end = t + j.hours;
                    if ((mask & bit) != 0 || t < j.earliest || end > j.deadline) continue;
                    long cost = (carbon ? emissions(j, t) : end) + dp[end][mask | bit];
                    if (cost < best) {
                        best = cost;
                        next = i;
                    }
                }
                // À coût égal, démarrer maintenant puis suivre l'ordre de saisie.
                if (dp[t + 1][mask] < best) {
                    best = dp[t + 1][mask];
                    next = -1;
                }
                dp[t][mask] = best;
                choice[t][mask] = next;
            }
        }
        if (dp[0][0] == infinity)
            throw new IllegalStateException("Aucun planning possible. Décalez une échéance ou réduisez une durée.");

        List<Slot> slots = new ArrayList<>();
        long total = 0;
        int mask = 0, time = 0;
        while (mask != all) {
            int i = choice[time][mask];
            if (i < 0) {
                time++;
                continue;
            }
            Job j = jobs.get(i);
            long mg = emissions(j, time);
            slots.add(new Slot(j.name, time, time + j.hours, mg));
            total += mg;
            mask |= 1 << i;
            time += j.hours;
        }
        return new Schedule(slots, total);
    }

    private long emissions(Job j, int t) {
        return (long) j.watts * (prefix[t + j.hours] - prefix[t]);
    }
}
