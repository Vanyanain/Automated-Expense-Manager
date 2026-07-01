package com.smartwallet.data.remote;

import java.util.List;

import okhttp3.MultipartBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.Streaming;

/**
 * REST surface of the Azure-hosted backend. All endpoints (except the public
 * rates proxy, which is harmless) expect a Firebase ID token in the
 * Authorization header — injected by {@link AuthInterceptor}.
 */
public interface SmartWalletApi {

    /** Exchange rates relative to a base currency (proxied + cached server-side). */
    @GET("api/rates")
    Call<Dtos.RatesResponse> getRates(@Query("base") String base);

    /** Upload an encrypted DB snapshot as multipart. */
    @Multipart
    @POST("api/backup")
    Call<Dtos.BackupResponse> uploadBackup(@Part MultipartBody.Part file);

    /** List the signed-in user's backups (most recent first). */
    @GET("api/backup")
    Call<List<Dtos.BackupInfo>> listBackups();

    /** Download a specific encrypted backup blob. */
    @Streaming
    @GET("api/backup/{backupId}")
    Call<ResponseBody> downloadBackup(@Path("backupId") String backupId);

    /** Render a PDF report server-side and stream it back. */
    @Streaming
    @POST("api/reports/pdf")
    Call<ResponseBody> renderPdf(@Body Dtos.PdfReportRequest request);

    /** Delete all of the signed-in user's cloud backups (account deletion). */
    @retrofit2.http.DELETE("api/backup")
    Call<Void> deleteAllBackups();
}
