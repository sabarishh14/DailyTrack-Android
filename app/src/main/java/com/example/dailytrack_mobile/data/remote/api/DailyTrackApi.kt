package com.example.dailytrack_mobile.data.remote.api

import com.example.dailytrack_mobile.data.remote.dto.AccessOptionsResponseDto
import com.example.dailytrack_mobile.data.remote.dto.AccessUserRequestDto
import com.example.dailytrack_mobile.data.remote.dto.AccessUserResponseDto
import com.example.dailytrack_mobile.data.remote.dto.AccessUsersResponseDto
import com.example.dailytrack_mobile.data.remote.dto.AccountDto
import com.example.dailytrack_mobile.data.remote.dto.CreateAccountRequestDto
import com.example.dailytrack_mobile.data.remote.dto.CreateAccountResponseDto
import com.example.dailytrack_mobile.data.remote.dto.DeleteAccountResponseDto
import com.example.dailytrack_mobile.data.remote.dto.MeResponseDto
import com.example.dailytrack_mobile.data.remote.dto.AddActivityRequestDto
import com.example.dailytrack_mobile.data.remote.dto.AddManualAssetRequestDto
import com.example.dailytrack_mobile.data.remote.dto.AddMediaResponseDto
import com.example.dailytrack_mobile.data.remote.dto.AddMovieDiaryRequestDto
import com.example.dailytrack_mobile.data.remote.dto.AddMovieRequestDto
import com.example.dailytrack_mobile.data.remote.dto.AddTransactionRequestDto
import com.example.dailytrack_mobile.data.remote.dto.BulkEditTransactionItemDto
import com.example.dailytrack_mobile.data.remote.dto.BudgetDto
import com.example.dailytrack_mobile.data.remote.dto.BudgetSuggestionsResponseDto
import com.example.dailytrack_mobile.data.remote.dto.BudgetsResponseDto
import com.example.dailytrack_mobile.data.remote.dto.LetterboxdSyncRequestDto
import com.example.dailytrack_mobile.data.remote.dto.PendingSheetSyncDto
import com.example.dailytrack_mobile.data.remote.dto.SheetsSyncResponseDto
import com.example.dailytrack_mobile.data.remote.dto.AddTvDiaryRequestDto
import com.example.dailytrack_mobile.data.remote.dto.AddTvShowRequestDto
import com.example.dailytrack_mobile.data.remote.dto.ApiResponseDto
import com.example.dailytrack_mobile.data.remote.dto.CategoriesResponseDto
import com.example.dailytrack_mobile.data.remote.dto.EquityHoldingDto
import com.example.dailytrack_mobile.data.remote.dto.AddFundRequestDto
import com.example.dailytrack_mobile.data.remote.dto.FundImportResponseDto
import com.example.dailytrack_mobile.data.remote.dto.FundSearchResponseDto
import com.example.dailytrack_mobile.data.remote.dto.FundSipRequestDto
import com.example.dailytrack_mobile.data.remote.dto.FundsResponseDto
import com.example.dailytrack_mobile.data.remote.dto.ManualAssetDto
import com.example.dailytrack_mobile.data.remote.dto.MediaFiltersResponseDto
import com.example.dailytrack_mobile.data.remote.dto.MediaLibraryResponseDto
import com.example.dailytrack_mobile.data.remote.dto.MediaSearchResponseDto
import com.example.dailytrack_mobile.data.remote.dto.MutualFundHoldingDto
import com.example.dailytrack_mobile.data.remote.dto.PhysicalActivityDto
import com.example.dailytrack_mobile.data.remote.dto.RoutineArchiveRequestDto
import com.example.dailytrack_mobile.data.remote.dto.RoutineRequestDto
import com.example.dailytrack_mobile.data.remote.dto.RoutineResponseDto
import com.example.dailytrack_mobile.data.remote.dto.RoutinesResponseDto
import com.example.dailytrack_mobile.data.remote.dto.SaveRoutineCheckInsRequestDto
import com.example.dailytrack_mobile.data.remote.dto.SaveRoutineCheckInsResponseDto
import com.example.dailytrack_mobile.data.remote.dto.PortfolioSnapshotDto
import com.example.dailytrack_mobile.data.remote.dto.TransactionsResponseDto
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

interface DailyTrackApi {

    @GET("/api/accounts")
    suspend fun getAccounts(): List<AccountDto>

    /** Every account, with those deleted but kept for their history ([AccountDto.archived]). */
    @GET("/api/accounts?include_archived=1")
    suspend fun getAccountsWithDeleted(): List<AccountDto>

    /** Deletes an account; one with transactions is hidden instead, its history kept. */
    @DELETE("/api/accounts")
    suspend fun deleteAccount(@Query("account") account: String): Response<DeleteAccountResponseDto>

    /**
     * Account settings; send only the fields to change. "" clears min_balance,
     * monthly_budget and real_balance; archived=false brings a deleted one back.
     */
    @PUT("/api/accounts")
    suspend fun updateAccount(@Body body: Map<String, @JvmSuppressWildcards Any>): ApiResponseDto

    /** Adds a savings account or a credit card. A refusal (bad name, taken) carries a message. */
    @POST("/api/accounts")
    suspend fun createAccount(@Body body: CreateAccountRequestDto): Response<CreateAccountResponseDto>

    /** Registers this phone for push alerts (low balance). */
    @POST("/api/devices")
    suspend fun registerDevice(@Body body: Map<String, String>): ApiResponseDto

    /** Signing out: this phone stops getting the person's alerts. */
    @POST("/api/devices/unregister")
    suspend fun unregisterDevice(@Body body: Map<String, String>): ApiResponseDto

    /** Changes the signed-in person's own settings (e.g. letterboxd_username). */
    @PUT("/api/me/settings")
    suspend fun updateMySettings(@Body body: Map<String, String>): ApiResponseDto

    @GET("/api/transactions")
    suspend fun getTransactions(
        @Query("limit") limit: Int = 100,
        @Query("offset") offset: Int = 0,
        @Query("month") month: String? = null,
        @Query("with_balances") withBalances: Int = 1
    ): TransactionsResponseDto

    @POST("/api/transactions")
    suspend fun addTransaction(
        @Body transaction: AddTransactionRequestDto
    ): ApiResponseDto

    /** Same endpoint with a list: the server saves the whole batch in one commit, or none of it. */
    @POST("/api/transactions")
    suspend fun addTransactions(
        @Body transactions: List<AddTransactionRequestDto>
    ): ApiResponseDto

    @PUT("/api/transactions/{id}")
    suspend fun updateTransaction(
        @Path("id") id: Long,
        @Body transaction: AddTransactionRequestDto
    ): ApiResponseDto

    @DELETE("/api/transactions/{id}")
    suspend fun deleteTransaction(
        @Path("id") id: Long
    ): ApiResponseDto

    @PUT("/api/transactions/bulk-edit")
    suspend fun bulkEditTransactions(
        @Body updates: List<BulkEditTransactionItemDto>
    ): ApiResponseDto

    @POST("/api/transactions/bulk-delete")
    suspend fun bulkDeleteTransactions(
        @Body ids: List<Long>
    ): ApiResponseDto

    @GET("/api/transactions/categories")
    suspend fun getCategories(): CategoriesResponseDto

    // ── Budgets ──────────────────────────────────────────────────────────────

    @GET("/api/budgets")
    suspend fun getBudgets(): BudgetsResponseDto

    /** Upserts every budget in one call; a limit of 0 or less deletes that budget. */
    @PUT("/api/budgets/bulk")
    suspend fun updateBudgetsBulk(
        @Body budgets: List<BudgetDto>
    ): ApiResponseDto

    @GET("/api/budgets/suggestions")
    suspend fun getBudgetSuggestions(): BudgetSuggestionsResponseDto

    @GET("/api/physical")
    suspend fun getPhysicalActivities(): List<PhysicalActivityDto>

    @POST("/api/physical")
    suspend fun addPhysicalActivity(
        @Body activity: AddActivityRequestDto
    ): ApiResponseDto

    /** [refresh] = 1: asked for by hand, so the server prices stocks and funds now
     *  rather than within half an hour (kite_daily.py). */
    @GET("/api/investments")
    suspend fun getInvestments(@Query("refresh") refresh: Int? = null): List<PortfolioSnapshotDto>

    /** When the prices are from (Daily) or the last Kite sync (Manual). */
    @GET("/api/investments/prices")
    suspend fun getPriceTimes(): com.example.dailytrack_mobile.data.remote.dto.PriceTimesDto

    @GET("/api/equity")
    suspend fun getEquityHoldings(): List<EquityHoldingDto>

    @GET("/api/investments/{date}/holdings")
    suspend fun getMutualFundHoldings(@Path("date") date: String): List<MutualFundHoldingDto>

    @GET("/api/investments/{date}/equity_holdings")
    suspend fun getEquityHoldingsForDate(@Path("date") date: String): List<EquityHoldingDto>

    /** One stock's or fund's value over time; [type] is EQUITY or MF. */
    @GET("/api/investments/history")
    suspend fun getHoldingHistory(
        @Query("symbol") symbol: String,
        @Query("type") type: String
    ): List<com.example.dailytrack_mobile.data.remote.dto.HoldingHistoryPointDto>

    @GET("/api/manual_assets")
    suspend fun getManualAssets(): List<ManualAssetDto>

    @POST("/api/manual_assets")
    suspend fun addManualAsset(
        @Body asset: AddManualAssetRequestDto
    ): ApiResponseDto

    @GET("/api/media/library")
    suspend fun getMediaLibrary(
        @Query("limit") limit: Int = 60,
        @Query("offset") offset: Int = 0,
        @Query("type") type: String = "all",
        @Query("status") status: String = "WATCHING",
        @Query("year") year: String = "all",
        @Query("month") month: String = "all",
        @Query("week") week: String = "all",
        @Query("language") language: String = "all",
        @Query("weekday") weekday: String = "all",
        @Query("rating") rating: String = "all"
    ): MediaLibraryResponseDto

    @GET("/api/media/filters")
    suspend fun getMediaFilters(): MediaFiltersResponseDto

    @GET("/api/media/search")
    suspend fun searchMedia(
        @Query("q") query: String
    ): MediaSearchResponseDto

    @POST("/api/movies")
    suspend fun addMovie(
        @Body request: AddMovieRequestDto
    ): AddMediaResponseDto

    @POST("/api/tv/shows")
    suspend fun addTvShow(
        @Body request: AddTvShowRequestDto
    ): AddMediaResponseDto

    @POST("/api/movies/diary")
    suspend fun addMovieDiary(
        @Body request: AddMovieDiaryRequestDto
    ): ApiResponseDto

    @POST("/api/tv/diary")
    suspend fun addTvDiary(
        @Body request: AddTvDiaryRequestDto
    ): ApiResponseDto

    @GET("/api/media/diary")
    suspend fun getMediaDiary(
        @Query("limit") limit: Int = 100,
        @Query("offset") offset: Int = 0,
        @Query("type") type: String = "all",
        @Query("show_id") showId: Int? = null
    ): com.example.dailytrack_mobile.data.remote.dto.MediaDiaryResponseDto

    @GET("/api/movies/tags")
    suspend fun getMovieTags(): com.example.dailytrack_mobile.data.remote.dto.MovieTagsResponseDto

    /** The log form's one-tap tags: this person's most used, first. */
    @GET("/api/media/tags")
    suspend fun getMediaTags(): com.example.dailytrack_mobile.data.remote.dto.MovieTagsResponseDto

    @GET("/api/movies/stats")
    suspend fun getMovieStats(
        @Query("year") year: String? = null
    ): com.example.dailytrack_mobile.data.remote.dto.MediaStatsResponseDto

    @GET("/api/tv/stats")
    suspend fun getTvStats(
        @Query("year") year: String? = null
    ): com.example.dailytrack_mobile.data.remote.dto.TvStatsResponseDto

    @GET("/api/movies/details/{tmdb_id}")
    suspend fun getMovieDetails(
        @Path("tmdb_id") tmdbId: Int
    ): com.example.dailytrack_mobile.data.remote.dto.MediaDetailsResponseDto

    @GET("/api/tv/details/{tmdb_id}")
    suspend fun getTvDetails(
        @Path("tmdb_id") tmdbId: Int
    ): com.example.dailytrack_mobile.data.remote.dto.MediaDetailsResponseDto

    @PUT("/api/movies/{id}")
    suspend fun updateMovieStatus(
        @Path("id") id: Int,
        @Body request: com.example.dailytrack_mobile.data.remote.dto.UpdateMediaStatusRequestDto
    ): ApiResponseDto

    @PUT("/api/tv/shows/{id}")
    suspend fun updateTvShowStatus(
        @Path("id") id: Int,
        @Body request: com.example.dailytrack_mobile.data.remote.dto.UpdateMediaStatusRequestDto
    ): ApiResponseDto

    @DELETE("/api/movies/{id}")
    suspend fun deleteMovie(
        @Path("id") id: Int
    ): ApiResponseDto

    @DELETE("/api/tv/shows/{id}")
    suspend fun deleteTvShow(
        @Path("id") id: Int
    ): ApiResponseDto

    @PUT("/api/movies/diary")
    suspend fun updateMovieDiary(
        @Body request: com.example.dailytrack_mobile.data.remote.dto.UpdateDiaryLogRequestDto
    ): ApiResponseDto

    @PUT("/api/tv/diary")
    suspend fun updateTvDiary(
        @Body request: com.example.dailytrack_mobile.data.remote.dto.UpdateDiaryLogRequestDto
    ): ApiResponseDto

    @retrofit2.http.HTTP(method = "DELETE", path = "/api/movies/diary", hasBody = true)
    suspend fun deleteMovieDiary(
        @Body request: com.example.dailytrack_mobile.data.remote.dto.DeleteDiaryLogRequestDto
    ): ApiResponseDto

    @retrofit2.http.HTTP(method = "DELETE", path = "/api/tv/diary", hasBody = true)
    suspend fun deleteTvDiary(
        @Body request: com.example.dailytrack_mobile.data.remote.dto.DeleteDiaryLogRequestDto
    ): ApiResponseDto

    @POST("/api/movies/{id}/rematch")
    suspend fun rematchMovie(
        @Path("id") id: Int,
        @Body request: com.example.dailytrack_mobile.data.remote.dto.RematchMediaRequestDto
    ): ApiResponseDto

    @POST("/api/tv/shows/{id}/rematch")
    suspend fun rematchTvShow(
        @Path("id") id: Int,
        @Body request: com.example.dailytrack_mobile.data.remote.dto.RematchMediaRequestDto
    ): ApiResponseDto

    // ── Outbound syncs & reconciliation ──────────────────────────────────────

    @GET("/api/sync/check-transactions")
    suspend fun getPendingSheetSyncCount(): PendingSheetSyncDto

    /** Pushes one batch of unsynced transactions; repeat while `hasMore` is true. */
    @POST("/api/sync/db-to-sheets")
    suspend fun syncTransactionsToSheets(): SheetsSyncResponseDto

    @POST("/api/sync/investments-to-sheets")
    suspend fun syncInvestmentsToSheets(): ApiResponseDto

    /** Runs OCR over screenshots in Drive and writes back verified balances. Slow. */
    @POST("/api/sync/ocr-balances")
    suspend fun reconcileBalancesFromScreenshots(): ApiResponseDto

    /** Streams newline-delimited JSON progress events; the last line is the summary. */
    @Streaming
    @POST("/api/movies/sync/rss")
    suspend fun syncLetterboxdRss(
        @Body request: LetterboxdSyncRequestDto
    ): Response<ResponseBody>

    /** A Letterboxd data export (ZIP or diary.csv); streams progress like the RSS sync. */
    @Streaming
    @Multipart
    @POST("/api/movies/import/letterboxd")
    suspend fun importLetterboxdExport(@Part file: MultipartBody.Part): Response<ResponseBody>

    /** Forgets one day's snapshot and the holdings behind it. */
    @DELETE("/api/investments/{date}")
    suspend fun deleteSnapshot(@Path("date") date: String): ApiResponseDto

    @GET("/")
    suspend fun checkHealth(): Response<ResponseBody>

    @GET("/test-db")
    suspend fun testDb(): Response<ResponseBody>

    @POST("/api/auth/firebase-login")
    suspend fun firebaseLogin(
        @Body request: com.example.dailytrack_mobile.data.remote.dto.FirebaseLoginRequestDto
    ): Response<com.example.dailytrack_mobile.data.remote.dto.FirebaseLoginResponseDto>

    // ---- Access control (see DT-Web/ACCESS_CONTROL.md) ----
    @GET("/api/auth/me")
    suspend fun getMyAccess(): Response<MeResponseDto>

    // ---- Sharing (view-only) and asking to join ----
    @GET("/api/shares")
    suspend fun getShares(): Response<com.example.dailytrack_mobile.data.remote.dto.SharesResponseDto>

    /** Empty modules stops sharing with them. */
    @PUT("/api/shares/{viewer}")
    suspend fun setShare(
        @Path("viewer") viewer: String,
        @Body body: com.example.dailytrack_mobile.data.remote.dto.ShareRequestDto
    ): Response<ApiResponseDto>

    @POST("/api/admin/requests/{email}/approve")
    suspend fun approveAccessRequest(@Path("email") email: String): Response<ApiResponseDto>

    @DELETE("/api/admin/requests/{email}")
    suspend fun declineAccessRequest(@Path("email") email: String): Response<ApiResponseDto>

    @GET("/api/admin/users")
    suspend fun getAccessUsers(): Response<AccessUsersResponseDto>

    @GET("/api/admin/access-options")
    suspend fun getAccessOptions(): Response<AccessOptionsResponseDto>

    @POST("/api/admin/users")
    suspend fun createAccessUser(@Body request: AccessUserRequestDto): Response<AccessUserResponseDto>

    @PUT("/api/admin/users/{email}")
    suspend fun updateAccessUser(
        @Path("email") email: String,
        @Body request: AccessUserRequestDto
    ): Response<AccessUserResponseDto>

    @DELETE("/api/admin/users/{email}")
    suspend fun deleteAccessUser(@Path("email") email: String): Response<AccessUserResponseDto>

    // ── Routines (personal to the signed-in person) ─────────────────────────

    @GET("/api/routines")
    suspend fun getRoutines(): Response<RoutinesResponseDto>

    /** Someone's routines shared with you, read-only (routines calls are otherwise always your own). */
    @GET("/api/routines")
    suspend fun getSharedRoutines(@retrofit2.http.Header("X-View-As") owner: String): Response<RoutinesResponseDto>

    @POST("/api/routines")
    suspend fun createRoutine(@Body body: RoutineRequestDto): Response<RoutineResponseDto>

    @PUT("/api/routines/{id}")
    suspend fun updateRoutine(@Path("id") id: Long, @Body body: RoutineRequestDto): Response<RoutineResponseDto>

    @PUT("/api/routines/{id}")
    suspend fun setRoutineArchived(@Path("id") id: Long, @Body body: RoutineArchiveRequestDto): Response<RoutineResponseDto>

    @DELETE("/api/routines/{id}")
    suspend fun deleteRoutine(@Path("id") id: Long): Response<ApiResponseDto>

    @POST("/api/routines/checkins")
    suspend fun saveRoutineCheckIns(@Body body: SaveRoutineCheckInsRequestDto): Response<SaveRoutineCheckInsResponseDto>

    // ── Stocks and ETFs added by hand ───────────────────────────────────────

    @GET("/api/stocks")
    suspend fun getStocks(): Response<com.example.dailytrack_mobile.data.remote.dto.StocksResponseDto>

    @GET("/api/stocks/search")
    suspend fun searchStocks(@Query("q") query: String): Response<com.example.dailytrack_mobile.data.remote.dto.StockSearchResponseDto>

    @POST("/api/stocks")
    suspend fun addStock(@Body body: com.example.dailytrack_mobile.data.remote.dto.StockTradeRequestDto): Response<com.example.dailytrack_mobile.data.remote.dto.StocksResponseDto>

    @POST("/api/stocks/{symbol}/trades")
    suspend fun addStockTrade(
        @Path("symbol") symbol: String,
        @Body body: com.example.dailytrack_mobile.data.remote.dto.StockTradeRequestDto
    ): Response<com.example.dailytrack_mobile.data.remote.dto.StocksResponseDto>

    @DELETE("/api/stocks/{symbol}/trades/{id}")
    suspend fun removeStockTrade(@Path("symbol") symbol: String, @Path("id") id: Long): Response<com.example.dailytrack_mobile.data.remote.dto.StocksResponseDto>

    @DELETE("/api/stocks/{symbol}")
    suspend fun removeStock(@Path("symbol") symbol: String): Response<com.example.dailytrack_mobile.data.remote.dto.StocksResponseDto>

    // ── Mutual funds held outside Kite ──────────────────────────────────────

    @GET("/api/funds")
    suspend fun getFunds(): Response<FundsResponseDto>

    @GET("/api/funds/search")
    suspend fun searchFunds(@Query("q") query: String): Response<FundSearchResponseDto>

    @POST("/api/funds")
    suspend fun addFund(@Body body: AddFundRequestDto): Response<FundsResponseDto>

    @DELETE("/api/funds/{code}")
    suspend fun removeFund(@Path("code") code: String): Response<FundsResponseDto>

    @POST("/api/funds/{code}/sip")
    suspend fun addFundSip(@Path("code") code: String, @Body body: FundSipRequestDto): Response<FundsResponseDto>

    @DELETE("/api/funds/sips/{id}")
    suspend fun stopFundSip(@Path("id") id: Long): Response<FundsResponseDto>

    /** MF Central's Excel, read once on the server and never kept. */
    @Multipart
    @POST("/api/funds/import")
    suspend fun importFundStatement(@Part file: MultipartBody.Part): Response<FundImportResponseDto>
}
