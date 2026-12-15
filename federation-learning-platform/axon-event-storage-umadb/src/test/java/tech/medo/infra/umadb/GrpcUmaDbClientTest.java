package tech.medo.infra.umadb;

import io.grpc.ServerBuilder;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import umadb.v1.DCBGrpc;
import umadb.v1.Umadb;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GrpcUmaDbClientTest {
    @Test
    void largeErrorTrailersPreserveAppendStatus() throws Exception {
        var server = ServerBuilder.forPort(0).addService(new DCBGrpc.DCBImplBase() {
            @Override
            public void append(Umadb.AppendRequest request, StreamObserver<Umadb.AppendResponse> observer) {
                observer.onError(Status.ABORTED.withDescription("x".repeat(16384)).asRuntimeException());
            }
        }).build().start();
        try (var client = new GrpcUmaDbClient(UmaDbEventStorageProperties.of(
                "127.0.0.1:" + server.getPort(), true, "", 1, Duration.ofSeconds(5)))) {
            var failure = assertThrows(CompletionException.class,
                    () -> client.append(new UmaDbClient.AppendRequest(List.of(), null)).join());
            assertEquals(Status.Code.ABORTED, Status.fromThrowable(failure).getCode());
        } finally {
            server.shutdownNow();
        }
    }
}
