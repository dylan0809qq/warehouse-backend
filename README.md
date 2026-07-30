# Warehouse Backend｜智慧倉儲後端

倉儲作業監控大屏（[warehouse-dashboard](https://github.com/dylan0809qq/warehouse-dashboard)）的後端服務。
Spring Boot 4 + Spring Data JPA + H2，提供大屏即時資料（REST + SSE）與倉儲管理的 CRUD / 出入庫作業 API。

> 個人作品專案，非商用。

## 技術棧

| 項目 | 選型 |
| --- | --- |
| 語言 / 框架 | Java 17・Spring Boot 4（Web MVC） |
| 資料庫 | H2（檔案模式，`./data/warehouse.mv.db`，免安裝） |
| ORM | Spring Data JPA（Hibernate） |
| 即時推播 | Server-Sent Events（`SseEmitter`） |
| 建置 | Maven（附 wrapper，免安裝 Maven） |

## 快速開始

```bash
# 需要 JDK 17+
./mvnw spring-boot:run
# 或
./mvnw package && java -jar target/warehouse-backend-0.0.1-SNAPSHOT.jar
```

服務起在 `http://localhost:8080`。第一次啟動會自動播種：
5 個庫區（360 庫位）、8 位人員、10 項貨品、約 65% 的初始庫存與一天份歷史作業紀錄。
刪掉 `data/` 資料夾即可重新播種。

H2 控制台：`http://localhost:8080/h2-console`（JDBC URL：`jdbc:h2:file:./data/warehouse;MODE=LEGACY`）

## 架構

```
web/         Controller + DTO（進出 API 一律 DTO，不曝露 entity）
service/     OperationService   入庫上架 / 出庫揀貨（唯一能動庫存的地方）
             DashboardService   從 DB 組大屏快照；趨勢/KPI 來自作業紀錄彙總
             LiveSimulator      虛擬作業員：每 5 秒隨機執行真實出入庫，讓大屏活著
             SnapshotBroadcaster SSE 廣播器
entity/      Zone / Location / Product / Employee / OperationLog（JPA）
repository/  Spring Data JPA Repository
model/       大屏快照的 record（欄位與前端 TS interface 一一對應）
config/      CORS、種子資料
```

設計重點：

- **庫存只有一條路可以改**：不管是管理頁的操作還是模擬器，都走 `OperationService`
  （交易性、自動選位、先進先出），所以大屏上每個數字都能對回一筆作業紀錄。
- **入庫自動選位**：先補同品項未滿的庫位，再開溫層相符庫區的空庫位，裝不下整筆回滾。
- **CRUD 即時反映**：每個寫入 API 結束都重組快照並用 SSE 推播，
  開著的大屏下一秒就會看到新貨架 / 新人員。

## API

### 大屏資料
| Method | Path | 說明 |
| --- | --- | --- |
| GET | `/api/dashboard/snapshot` | 當前完整快照 |
| GET | `/api/dashboard/stream` | SSE 串流，資料變動即推 `snapshot` 事件 |

### 出入庫作業
| Method | Path | 說明 |
| --- | --- | --- |
| POST | `/api/operations/inbound` | 入庫上架 `{sku, quantity, operator?}`，回覆分配到的庫位 |
| POST | `/api/operations/outbound` | 出庫揀貨（先進先出），庫存不足回 400 |
| GET | `/api/operations/logs` | 最近 50 筆作業紀錄 |

### 主檔維護（CRUD）
| Method | Path | 說明 |
| --- | --- | --- |
| GET / POST | `/api/zones`，PUT / DELETE `/api/zones/{id}` | 庫區（建立時自動展開庫位） |
| GET / POST | `/api/employees`，PUT / DELETE `/api/employees/{id}` | 作業人員 |
| GET / POST | `/api/products`，PUT / DELETE `/api/products/{id}` | 貨品主檔（回應含即時庫存；有庫存時不可改溫層/刪除） |

三種主檔都支援 `photo` 欄位（Data URL）：前端縮圖後直接存 DB 的簡化做法，
正式系統應改存物件儲存（S3/MinIO），DB 只留 URL。

業務錯誤統一回 `400 {"message": "..."}`（例如「庫存不足」「庫區代碼已存在」）。

## 搭配前端

前端 `ng serve` 已設定 proxy（`/api` → `localhost:8080`），先啟動本服務再啟動前端即可。
