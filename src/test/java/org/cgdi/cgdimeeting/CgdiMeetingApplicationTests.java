package org.cgdi.cgdimeeting;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.nio.file.Path;
import java.util.*;
import com.google.protobuf.util.JsonFormat;

import java.io.IOException;

import io.livekit.server.RoomServiceClient;
import livekit.LivekitModels;
import retrofit2.Call;
import retrofit2.Response;


@SpringBootTest
class CgdiMeetingApplicationTests {

    @Value("${livekit.api-key}")
    String apiKey;

    @Value("${livekit.api-secret}")
    String apiSecret;

    @Value("${livekit.server-url}")
    String serverUrl;

    @Test
    void contextLoads() {
        // 创建一个固定大小的线程池
        ExecutorService executor = Executors.newFixedThreadPool(3);
        // 提交多个任务
        for (int i = 1; i <= 5; i++) {
            int taskId = i;
            executor.submit(() -> {
                System.out.println("任务 " + taskId + " 正在执行，线程名：" + Thread.currentThread().getName());
                try {
                    Thread.sleep(1500);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
                System.out.println("任务 " + taskId + " 执行完毕");
            });
        }

        // 关闭线程池
        executor.shutdown();

        for(int i = 1; i <=5; i++) {
            int taskId = i;
            executor.submit(() -> {
                System.out.printf("任务" + taskId + "正在执行" + Thread.currentThread().getName());
                try {
                    Thread.sleep(1500);
                }catch (InterruptedException e){
                    e.printStackTrace();
                }
            });
        }
        // 关闭线程池
        executor.shutdown();

    }

    @Test
    void testLiveKit() throws IOException, InterruptedException {

        RoomServiceClient client = RoomServiceClient.createClient(
                serverUrl,
                apiKey,
                apiSecret);

        Call<LivekitModels.Room> call = client.createRoom("123");
        Response<LivekitModels.Room> response = call.execute(); // Use call.enqueue for async
        LivekitModels.Room room = response.body();

        System.out.println(JsonFormat.printer().print(room));
    }

}
