import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class Broker {
	private static final Map<String, String> ADVERTISED_LISTENERS =
			Map.of(
					"EXTERNAL", "localhost:9092",
					"INTERNAL", "broker:9093"
			);

	private static Thread startListener(String listenerName, int port) {
		return Thread.ofVirtual()
				.name(listenerName + "-acceptor")
				.start(() -> {
					try (ServerSocket server = new ServerSocket(port)) {
						System.out.println("Listening on " + listenerName + ":" + port);
						while (!Thread.currentThread().isInterrupted()) {
							Socket client = server.accept();
							Thread.ofVirtual()
									.name(listenerName + "-connection")
									.start(() -> handleRequest(listenerName, client));
						}
					} catch (IOException e) {
						throw new RuntimeException(listenerName + " failed", e);
					}
				});
	}

	private static void handleRequest(String listenerName, Socket socket
	) {
		try (socket) {

			System.out.printf(
					"Listener=%s | Local=%s | Remote=%s%n",
					listenerName,
					socket.getLocalSocketAddress(),
					socket.getRemoteSocketAddress()
			);
			String address = ADVERTISED_LISTENERS.get(listenerName);
			sendData(socket, address);

		} catch (IOException e) {
			System.err.println(
					listenerName + " connection failed: " + e.getMessage()
			);
		}
	}

	private static void sendData(Socket socket, String address) throws IOException {
		byte[] payload = address.getBytes(StandardCharsets.UTF_8);

		DataOutputStream out =
				new DataOutputStream(socket.getOutputStream());

		out.writeInt(payload.length);
		out.write(payload);
		out.flush();
	}

	public static void main(String[] args) throws InterruptedException {
		Thread external = startListener("EXTERNAL", 9092);
		Thread internal = startListener("INTERNAL", 9093);
		external.join();
		internal.join();
	}
}