import java.io.DataInputStream;
import java.io.IOException;
import java.net.Socket;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public class Producer {
	private static final int MAX_FRAME_SIZE = 1024;

	public static void main(String[] args) throws Exception {

		try (Socket socket = new Socket(args[0], Integer.parseInt(args[1]))) {
			socket.setSoTimeout(5000);
			System.out.println("Local: "
					+ socket.getLocalSocketAddress());

			System.out.println("Remote: "
					+ socket.getRemoteSocketAddress());

			dataRead(socket);
		}
	}

	private static void dataRead(Socket socket) throws IOException {
		DataInputStream in =
				new DataInputStream(socket.getInputStream());
		int length = validateLength(in);

		byte[] payload = new byte[length];
		in.readFully(payload);

		String dataFromBroker = new String(payload, StandardCharsets.UTF_8);
		System.out.println("Discovered broker: " + dataFromBroker);
		receiveAllCall(dataFromBroker);
	}

	private static int validateLength(DataInputStream in) throws IOException {
		int length = in.readInt();

		if (length <= 0 || length > MAX_FRAME_SIZE) {
			throw new IOException("Invalid frame size: " + length);
		}
		return length;
	}

	private static void receiveAllCall(String dataFromBroker) throws IOException {
		String[] endpoint = dataFromBroker.split(":");

		try (Socket discoveredBroker = new Socket(
				endpoint[0],
				Integer.parseInt(endpoint[1]))) {

			System.out.println("Discovered broker connected");
		}
	}
}