package com.dylanhsu.warehouse.service;

import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.dylanhsu.warehouse.model.DashboardSnapshot;

/**
 * SSE 廣播器：管理所有連線中的大屏，快照更新時推給每一個。
 *
 * 為什麼選 SSE 而不是 WebSocket：
 * 大屏是「後端單向推、前端只收」的場景，SSE 就夠了，
 * 而且瀏覽器的 EventSource 內建自動重連，前端不用自己寫重試。
 *
 * emitter 清單用 CopyOnWriteArrayList：
 * 廣播（遍歷）發生在排程執行緒、註冊/移除發生在 HTTP 執行緒，
 * 這個結構讓遍歷時不用鎖，代價是寫入要複製整個陣列 ——
 * 連線數（大屏數量）很少、廣播很頻繁，正好是它擅長的讀多寫少。
 */
@Component
public class SnapshotBroadcaster {

    private final CopyOnWriteArrayList<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    /** 新的大屏連上來：登記 emitter，斷線時自動移除 */
    public SseEmitter register() {
        // timeout 給 0 表示不逾時，連線由客戶端斷開或發送失敗時才清掉
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError((error) -> emitters.remove(emitter));
        return emitter;
    }

    /** 把新快照推給所有連線；推不動的（斷線）就地移除 */
    public void publish(DashboardSnapshot snapshot) {
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event()
                        .name("snapshot")
                        .data(snapshot, MediaType.APPLICATION_JSON));
            } catch (Exception ex) {
                // 客戶端關頁面後第一次 send 會丟 IOException，這是正常的清理時機
                emitters.remove(emitter);
            }
        }
    }

    /** 給單一連線送一次快照（剛連上時立刻給當前資料，不用等下一次排程） */
    public void sendTo(SseEmitter emitter, DashboardSnapshot snapshot) {
        try {
            emitter.send(SseEmitter.event()
                    .name("snapshot")
                    .data(snapshot, MediaType.APPLICATION_JSON));
        } catch (Exception ex) {
            emitters.remove(emitter);
            emitter.complete();
        }
    }
}
