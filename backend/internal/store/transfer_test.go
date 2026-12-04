package store

import (
	"context"
	"errors"
	"path/filepath"
	"testing"
	"time"
)

func TestTransferJobCreationIsIdempotentAndDetectsConflicts(t *testing.T) {
	ctx := context.Background()
	dataStore, err := Open(ctx, filepath.Join(t.TempDir(), "media-hub.db"))
	if err != nil {
		t.Fatal(err)
	}
	defer dataStore.Close()

	if _, err := dataStore.EnsureAdmin(ctx, "password-hash"); err != nil {
		t.Fatal(err)
	}
	admin, exists, err := dataStore.Admin(ctx)
	if err != nil || !exists {
		t.Fatalf("read admin: exists=%v err=%v", exists, err)
	}
	job := TransferJob{
		ID: "job-one", UserID: admin.ID, IdempotencyKey: "request_one",
		RequestHash: []byte("same-hash"), SelectionToken: "encrypted-token",
		SourceID: "frame", CandidateID: "frame:item", Title: "Movie",
		MediaType: "movie", State: "queued", CreatedAt: 100, UpdatedAt: 100,
	}
	createdJob, created, err := dataStore.CreateTransferJob(ctx, job)
	if err != nil || !created || createdJob.ID != job.ID {
		t.Fatalf("create transfer: created=%v job=%#v err=%v", created, createdJob, err)
	}

	duplicate := job
	duplicate.ID = "job-two"
	existing, created, err := dataStore.CreateTransferJob(ctx, duplicate)
	if err != nil || created || existing.ID != job.ID {
		t.Fatalf("repeat transfer: created=%v job=%#v err=%v", created, existing, err)
	}

	duplicate.RequestHash = []byte("different-hash")
	if _, _, err := dataStore.CreateTransferJob(ctx, duplicate); !errors.Is(err, ErrIdempotencyConflict) {
		t.Fatalf("conflicting transfer error = %v", err)
	}
}

func TestInterruptedQMediaSyncSubmissionRequiresAttention(t *testing.T) {
	ctx := context.Background()
	dataStore, err := Open(ctx, filepath.Join(t.TempDir(), "media-hub.db"))
	if err != nil {
		t.Fatal(err)
	}
	defer dataStore.Close()
	if _, err := dataStore.EnsureAdmin(ctx, "password-hash"); err != nil {
		t.Fatal(err)
	}
	admin, _, err := dataStore.Admin(ctx)
	if err != nil {
		t.Fatal(err)
	}
	job := TransferJob{
		ID: "job-interrupted", UserID: admin.ID, IdempotencyKey: "request_interrupted",
		RequestHash: []byte("hash"), SelectionToken: "encrypted-token",
		SourceID: "frame", CandidateID: "frame:item", Title: "Movie",
		MediaType: "movie", State: "queued", CreatedAt: 100, UpdatedAt: 100,
	}
	if _, _, err := dataStore.CreateTransferJob(ctx, job); err != nil {
		t.Fatal(err)
	}
	job.State = "submitting_sync"
	job.UpdatedAt = 110
	if updated, err := dataStore.UpdateTransferJob(ctx, job, "queued", "submit"); err != nil || !updated {
		t.Fatalf("transition transfer: updated=%v err=%v", updated, err)
	}

	if err := dataStore.MarkInterruptedSyncSubmissions(ctx, time.Unix(120, 0)); err != nil {
		t.Fatal(err)
	}
	recovered, err := dataStore.TransferJob(ctx, admin.ID, job.ID)
	if err != nil {
		t.Fatal(err)
	}
	if recovered.State != "needs_attention" || !recovered.Retryable || recovered.ResumeState != "transferred" {
		t.Fatalf("unexpected recovered job: %#v", recovered)
	}
}

func TestRetryTransferJobResetsAttempts(t *testing.T) {
	ctx := context.Background()
	dataStore, err := Open(ctx, filepath.Join(t.TempDir(), "media-hub.db"))
	if err != nil {
		t.Fatal(err)
	}
	defer dataStore.Close()
	if _, err := dataStore.EnsureAdmin(ctx, "password-hash"); err != nil {
		t.Fatal(err)
	}
	admin, _, err := dataStore.Admin(ctx)
	if err != nil {
		t.Fatal(err)
	}
	job := TransferJob{
		ID: "retry-attempts", UserID: admin.ID, IdempotencyKey: "request_retry_attempts",
		RequestHash: []byte("hash"), SelectionToken: "encrypted", SourceID: "sidhub",
		CandidateID: "candidate", Title: "Movie", MediaType: "movie", TMDBID: "123",
		State: "queued", CreatedAt: 100, UpdatedAt: 100,
	}
	if _, _, err := dataStore.CreateTransferJob(ctx, job); err != nil {
		t.Fatal(err)
	}
	job.State = "failed"
	job.ResumeState = "indexing_emby"
	job.Retryable = true
	job.Attempts = 6
	job.ErrorCode = "emby_index_unavailable"
	job.UpdatedAt = 101
	if updated, err := dataStore.UpdateTransferJob(ctx, job, "queued", "prepare attempts"); err != nil || !updated {
		t.Fatalf("prepare retry attempts: updated=%v err=%v", updated, err)
	}
	retried, err := dataStore.RetryTransferJob(ctx, admin.ID, job.ID, time.Unix(200, 0))
	if err != nil {
		t.Fatal(err)
	}
	if retried.State != "indexing_emby" || retried.Attempts != 0 {
		t.Fatalf("retried=%#v", retried)
	}
	loaded, err := dataStore.TransferJob(ctx, admin.ID, job.ID)
	if err != nil {
		t.Fatal(err)
	}
	if loaded.Attempts != 0 || loaded.State != "indexing_emby" {
		t.Fatalf("loaded=%#v", loaded)
	}
}

func TestTransferJobWarningRoundTripAndRetryClearsIt(t *testing.T) {
	ctx := context.Background()
	dataStore, err := Open(ctx, filepath.Join(t.TempDir(), "media-hub.db"))
	if err != nil {
		t.Fatal(err)
	}
	defer dataStore.Close()
	if _, err := dataStore.EnsureAdmin(ctx, "password-hash"); err != nil {
		t.Fatal(err)
	}
	admin, _, err := dataStore.Admin(ctx)
	if err != nil {
		t.Fatal(err)
	}
	var column string
	if err := dataStore.database.QueryRowContext(ctx, `SELECT name FROM pragma_table_info('transfer_jobs') WHERE name = 'warning'`).Scan(&column); err != nil || column != "warning" {
		t.Fatalf("warning column = %q err=%v", column, err)
	}
	job := TransferJob{
		ID: "job-warning", UserID: admin.ID, IdempotencyKey: "request_warning",
		RequestHash: []byte("hash"), SelectionToken: "selection-token", SourceID: "frame",
		CandidateID: "frame:item", Title: "Show", MediaType: "series", TMDBID: "321",
		State: "queued", CreatedAt: 100, UpdatedAt: 100,
	}
	if _, _, err := dataStore.CreateTransferJob(ctx, job); err != nil {
		t.Fatal(err)
	}
	created, err := dataStore.TransferJob(ctx, admin.ID, job.ID)
	if err != nil || created.Warning != "" {
		t.Fatalf("created warning=%q err=%v", created.Warning, err)
	}
	warning := "播放验证未通过：媒体尚未具备播放信息"
	job.State = "completed"
	job.Warning = warning
	job.UpdatedAt = 110
	if updated, err := dataStore.UpdateTransferJob(ctx, job, "queued", "验证警告"); err != nil || !updated {
		t.Fatalf("update warning: updated=%v err=%v", updated, err)
	}
	loaded, err := dataStore.TransferJob(ctx, admin.ID, job.ID)
	if err != nil || loaded.Warning != warning {
		t.Fatalf("loaded warning=%q err=%v", loaded.Warning, err)
	}
	listed, err := dataStore.ListTransferJobs(ctx, admin.ID, 10, false)
	if err != nil || len(listed) != 1 || listed[0].Warning != warning {
		t.Fatalf("listed=%#v err=%v", listed, err)
	}
	job.State = "failed"
	job.ResumeState = "verifying_playback"
	job.Retryable = true
	job.Warning = warning
	job.UpdatedAt = 120
	if updated, err := dataStore.UpdateTransferJob(ctx, job, "completed", "prepare retry"); err != nil || !updated {
		t.Fatalf("prepare retry: updated=%v err=%v", updated, err)
	}
	retried, err := dataStore.RetryTransferJob(ctx, admin.ID, job.ID, time.Unix(200, 0))
	if err != nil {
		t.Fatal(err)
	}
	if retried.Warning != "" || retried.State != "verifying_playback" || retried.ErrorMessage != "" {
		t.Fatalf("retried=%#v", retried)
	}
	cleared, err := dataStore.TransferJob(ctx, admin.ID, job.ID)
	if err != nil || cleared.Warning != "" {
		t.Fatalf("cleared warning=%q err=%v", cleared.Warning, err)
	}
}

func TestRetryTransferUsesPersistedResumeStateAndRecoversDamagedSourceJob(t *testing.T) {
	ctx := context.Background()
	dataStore, err := Open(ctx, filepath.Join(t.TempDir(), "media-hub.db"))
	if err != nil {
		t.Fatal(err)
	}
	defer dataStore.Close()
	if _, err := dataStore.EnsureAdmin(ctx, "password-hash"); err != nil {
		t.Fatal(err)
	}
	admin, _, err := dataStore.Admin(ctx)
	if err != nil {
		t.Fatal(err)
	}
	tests := []struct {
		name           string
		state          string
		resumeState    string
		selectionToken string
		providerToken  string
		errorCode      string
		wantState      string
		wantErr        error
	}{
		{name: "source-unknown", state: "needs_attention", resumeState: "transferring", selectionToken: "encrypted", wantState: "transferring"},
		{name: "sync-unknown", state: "needs_attention", resumeState: "transferred", providerToken: "provider", wantState: "transferred"},
		{name: "legacy-attention", state: "needs_attention", selectionToken: "encrypted", wantState: "transferred"},
		{name: "damaged-source-retry", state: "failed", selectionToken: "encrypted", errorCode: "provider_state_invalid", wantState: "transferring"},
		{name: "unrecoverable-provider-state", state: "failed", errorCode: "provider_state_invalid", wantErr: ErrTransferNotRetryable},
	}
	for index, test := range tests {
		t.Run(test.name, func(t *testing.T) {
			job := TransferJob{
				ID: test.name, UserID: admin.ID, IdempotencyKey: "retry_case_" + test.name,
				RequestHash: []byte("hash"), SelectionToken: test.selectionToken,
				SourceID: "juying", CandidateID: "candidate", Title: "Movie", MediaType: "movie", TMDBID: "123",
				State: "queued", CreatedAt: int64(100 + index), UpdatedAt: int64(100 + index),
			}
			if _, _, err := dataStore.CreateTransferJob(ctx, job); err != nil {
				t.Fatal(err)
			}
			job.State = test.state
			job.ResumeState = test.resumeState
			job.ProviderToken = test.providerToken
			job.ErrorCode = test.errorCode
			job.Retryable = test.state == "needs_attention"
			job.UpdatedAt++
			if updated, err := dataStore.UpdateTransferJob(ctx, job, "queued", "prepare retry case"); err != nil || !updated {
				t.Fatalf("prepare retry case: updated=%v err=%v", updated, err)
			}
			retried, err := dataStore.RetryTransferJob(ctx, admin.ID, job.ID, time.Unix(200, 0))
			if !errors.Is(err, test.wantErr) {
				t.Fatalf("error = %v, want %v", err, test.wantErr)
			}
			if test.wantErr == nil && retried.State != test.wantState {
				t.Fatalf("state = %q, want %q", retried.State, test.wantState)
			}
		})
	}
}

func TestInterruptedNotificationIsNotAutomaticallyReplayed(t *testing.T) {
	ctx := context.Background()
	dataStore, err := Open(ctx, filepath.Join(t.TempDir(), "media-hub.db"))
	if err != nil {
		t.Fatal(err)
	}
	defer dataStore.Close()
	if _, err := dataStore.EnsureAdmin(ctx, "password-hash"); err != nil {
		t.Fatal(err)
	}
	admin, _, err := dataStore.Admin(ctx)
	if err != nil {
		t.Fatal(err)
	}
	now := time.Unix(1_720_000_000, 0).UTC()
	if _, _, err := dataStore.CreateTransferJob(ctx, TransferJob{
		ID: "job-notify", UserID: admin.ID, IdempotencyKey: "request_notify",
		RequestHash: []byte("hash"), SelectionToken: "encrypted", SourceID: "frame",
		CandidateID: "candidate", Title: "Movie", Year: 2026, MediaType: "movie", TMDBID: "123",
		State: "completed", CreatedAt: now.Unix(), UpdatedAt: now.Unix(),
	}); err != nil {
		t.Fatal(err)
	}
	if err := dataStore.EnsureTerminalNotifications(ctx, now); err != nil {
		t.Fatal(err)
	}
	item, found, err := dataStore.NextTransferNotification(ctx, now)
	if err != nil || !found {
		t.Fatalf("notification found=%v err=%v", found, err)
	}
	if begun, err := dataStore.BeginTransferNotification(ctx, item, now); err != nil || !begun {
		t.Fatalf("notification begun=%v err=%v", begun, err)
	}
	if err := dataStore.MarkInterruptedNotifications(ctx, now.Add(time.Second)); err != nil {
		t.Fatal(err)
	}
	if _, found, err := dataStore.NextTransferNotification(ctx, now.Add(time.Minute)); err != nil || found {
		t.Fatalf("interrupted notification runnable=%v err=%v", found, err)
	}
	items, err := dataStore.ListTransferNotifications(ctx, admin.ID, 10)
	if err != nil || len(items) != 1 || items[0].State != "needs_attention" {
		t.Fatalf("notifications=%#v err=%v", items, err)
	}
	if _, err := dataStore.RetryTransferNotificationByUser(
		ctx, admin.ID, item.JobID, item.EventType, now.Add(2*time.Second),
	); err != nil {
		t.Fatal(err)
	}
	if _, found, err := dataStore.NextTransferNotification(ctx, now.Add(time.Minute)); err != nil || !found {
		t.Fatalf("explicitly retried notification runnable=%v err=%v", found, err)
	}
}

func TestNextTransferNotificationIncludesJobError(t *testing.T) {
	ctx := context.Background()
	dataStore, err := Open(ctx, filepath.Join(t.TempDir(), "media-hub.db"))
	if err != nil {
		t.Fatal(err)
	}
	defer dataStore.Close()
	if _, err := dataStore.EnsureAdmin(ctx, "password-hash"); err != nil {
		t.Fatal(err)
	}
	admin, _, err := dataStore.Admin(ctx)
	if err != nil {
		t.Fatal(err)
	}
	now := time.Unix(1_720_000_100, 0).UTC()
	job, _, err := dataStore.CreateTransferJob(ctx, TransferJob{
		ID: "job-error", UserID: admin.ID, IdempotencyKey: "request_error",
		RequestHash: []byte("hash-error"), SelectionToken: "encrypted", SourceID: "frame",
		CandidateID: "candidate", Title: "Movie", Year: 2026, MediaType: "movie", TMDBID: "123",
		State: "failed", CreatedAt: now.Unix(), UpdatedAt: now.Unix(),
	})
	if err != nil {
		t.Fatal(err)
	}
	job.ErrorMessage = "QMediaSync 的 115 授权已失效，请到 QMediaSync「网盘账号」重新授权后再重试任务"
	job.UpdatedAt = now.Unix()
	if ok, err := dataStore.UpdateTransferJob(ctx, job, "failed", "同步失败"); err != nil || !ok {
		t.Fatalf("update job ok=%v err=%v", ok, err)
	}
	if err := dataStore.EnsureTerminalNotifications(ctx, now); err != nil {
		t.Fatal(err)
	}
	item, found, err := dataStore.NextTransferNotification(ctx, now)
	if err != nil || !found {
		t.Fatalf("notification found=%v err=%v", found, err)
	}
	if item.ErrorMessage != job.ErrorMessage {
		t.Fatalf("error message=%q", item.ErrorMessage)
	}
}

func TestTransferArchiveOnlyHidesTerminalNonRetryableJobs(t *testing.T) {
	ctx := context.Background()
	dataStore, err := Open(ctx, filepath.Join(t.TempDir(), "media-hub.db"))
	if err != nil {
		t.Fatal(err)
	}
	defer dataStore.Close()
	if _, err := dataStore.EnsureAdmin(ctx, "password-hash"); err != nil {
		t.Fatal(err)
	}
	admin, _, err := dataStore.Admin(ctx)
	if err != nil {
		t.Fatal(err)
	}

	create := func(id, state string, retryable bool, createdAt int64) {
		t.Helper()
		job := TransferJob{
			ID: id, UserID: admin.ID, IdempotencyKey: "archive_" + id, RequestHash: []byte("hash"),
			SelectionToken: "token", SourceID: "frame", CandidateID: id, Title: id, MediaType: "movie",
			State: "queued", CreatedAt: createdAt, UpdatedAt: createdAt,
		}
		if _, _, err := dataStore.CreateTransferJob(ctx, job); err != nil {
			t.Fatal(err)
		}
		if state != "queued" || retryable {
			job.State = state
			job.Retryable = retryable
			job.UpdatedAt++
			if updated, err := dataStore.UpdateTransferJob(ctx, job, "queued", "prepare archive case"); err != nil || !updated {
				t.Fatalf("prepare archive case: updated=%v err=%v", updated, err)
			}
		}
	}
	create("completed", "completed", false, 100)
	create("failed", "failed", false, 101)
	create("running", "queued", false, 102)
	create("retryable", "failed", true, 103)

	archived, err := dataStore.SetTransferArchived(ctx, admin.ID, "completed", true, time.Unix(200, 0))
	if err != nil || archived.ArchivedAt != 200 {
		t.Fatalf("archive completed job: job=%#v err=%v", archived, err)
	}
	if _, err := dataStore.SetTransferArchived(ctx, admin.ID, "failed", true, time.Unix(201, 0)); !errors.Is(err, ErrTransferNotArchivable) {
		t.Fatalf("failed archive error = %v", err)
	}
	if _, err := dataStore.SetTransferArchived(ctx, admin.ID, "running", true, time.Unix(201, 0)); !errors.Is(err, ErrTransferNotArchivable) {
		t.Fatalf("running archive error = %v", err)
	}
	if _, err := dataStore.SetTransferArchived(ctx, admin.ID, "retryable", true, time.Unix(201, 0)); !errors.Is(err, ErrTransferNotArchivable) {
		t.Fatalf("retryable archive error = %v", err)
	}

	active, err := dataStore.ListTransferJobs(ctx, admin.ID, 10, false)
	if err != nil || len(active) != 3 {
		t.Fatalf("active jobs=%#v err=%v", active, err)
	}
	archives, err := dataStore.ListTransferJobs(ctx, admin.ID, 10, true)
	if err != nil || len(archives) != 1 || archives[0].ID != "completed" {
		t.Fatalf("archived jobs=%#v err=%v", archives, err)
	}
	restored, err := dataStore.SetTransferArchived(ctx, admin.ID, "completed", false, time.Unix(202, 0))
	if err != nil || restored.ArchivedAt != 0 {
		t.Fatalf("restore job=%#v err=%v", restored, err)
	}
	events, err := dataStore.TransferEvents(ctx, admin.ID, "completed")
	if err != nil || len(events) < 2 || events[len(events)-2].Message != "任务已归档" || events[len(events)-1].Message != "任务已恢复到当前列表" {
		t.Fatalf("archive events=%#v err=%v", events, err)
	}
	active, err = dataStore.ListTransferJobs(ctx, admin.ID, 10, false)
	if err != nil || len(active) != 4 {
		t.Fatalf("restored active jobs=%#v err=%v", active, err)
	}
	if err := dataStore.DeleteTransferJob(ctx, admin.ID, "failed"); err != nil {
		t.Fatalf("delete failed job: %v", err)
	}
	if err := dataStore.DeleteTransferJob(ctx, admin.ID, "completed"); !errors.Is(err, ErrTransferNotDeletable) {
		t.Fatalf("completed delete error = %v", err)
	}
	if err := dataStore.DeleteTransferJob(ctx, admin.ID, "running"); !errors.Is(err, ErrTransferNotDeletable) {
		t.Fatalf("running delete error = %v", err)
	}
	if _, err := dataStore.TransferJob(ctx, admin.ID, "failed"); !errors.Is(err, ErrTransferNotFound) {
		t.Fatalf("deleted job still readable: %v", err)
	}
}
