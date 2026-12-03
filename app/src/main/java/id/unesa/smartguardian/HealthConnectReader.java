package id.unesa.smartguardian;

import android.content.Context;
import android.health.connect.HealthConnectException;
import android.health.connect.HealthConnectManager;
import android.health.connect.ReadRecordsRequestUsingFilters;
import android.health.connect.ReadRecordsResponse;
import android.health.connect.TimeInstantRangeFilter;
import android.health.connect.datatypes.HeartRateRecord;
import android.os.OutcomeReceiver;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Membaca detak jantung yang disinkronkan aplikasi smartband ke Health Connect (Android 14+, API bawaan
 * sistem, tanpa pustaka tambahan). Hanya dipanggil bila {@link HeartRate#hcAvailable()}.
 */
final class HealthConnectReader {
    private HealthConnectReader() {}

    static void read(Context c) {
        if (!HeartRate.hcPermOk(c)) return;
        HealthConnectManager m = c.getSystemService(HealthConnectManager.class);
        if (m == null) return;
        final long since = Math.max(Store.p(c).getLong("hcLast", 0), System.currentTimeMillis() - 30 * 60_000L);
        ReadRecordsRequestUsingFilters<HeartRateRecord> req = new ReadRecordsRequestUsingFilters.Builder<>(HeartRateRecord.class)
                .setTimeRangeFilter(new TimeInstantRangeFilter.Builder()
                        .setStartTime(Instant.ofEpochMilli(since + 1))
                        .setEndTime(Instant.now())
                        .build())
                .build();
        m.readRecords(req, Executors.newSingleThreadExecutor(), new OutcomeReceiver<ReadRecordsResponse<HeartRateRecord>, HealthConnectException>() {
            @Override public void onResult(ReadRecordsResponse<HeartRateRecord> r) {
                Map<Long, int[]> perMin = new HashMap<>();
                long newest = since; int newestBpm = 0;
                for (HeartRateRecord rec : r.getRecords()) {
                    for (HeartRateRecord.HeartRateSample s : rec.getSamples()) {
                        long at = s.getTime().toEpochMilli();
                        int b = (int) s.getBeatsPerMinute();
                        if (at <= since || b < 30 || b > 230) continue;
                        int[] a = perMin.get(at / 60_000L);
                        if (a == null) perMin.put(at / 60_000L, a = new int[2]);
                        a[0] += b; a[1]++;
                        if (at > newest) { newest = at; newestBpm = b; }
                    }
                }
                long curMin = System.currentTimeMillis() / 60_000L;
                long done = since;
                for (Map.Entry<Long, int[]> e : perMin.entrySet()) {
                    if (e.getKey() >= curMin) continue; // menit berjalan dibaca lagi nanti
                    long at = e.getKey() * 60_000L;
                    HeartRate.addMinute(c, at, Math.round(e.getValue()[0] / (float) e.getValue()[1]), HeartRate.activeAt(at));
                    done = Math.max(done, at + 59_999L);
                }
                Store.p(c).edit().putLong("hcLast", done).apply();
                if (newestBpm > 0) HeartRate.latest(newestBpm, newest, "Health Connect");
            }
            @Override public void onError(HealthConnectException e) { }
        });
    }
}
