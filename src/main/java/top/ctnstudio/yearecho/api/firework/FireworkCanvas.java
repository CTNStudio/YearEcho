package top.ctnstudio.yearecho.api.firework;

import java.util.Arrays;
import java.util.Base64;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/** 每格 0 为透明，1 到 16 为染料编号加一。只在提交笔画时压缩。 */
public final class FireworkCanvas {
	public static final int SIZE = 128;
	public static final int AREA = SIZE * SIZE;
	public static final FireworkCanvas EMPTY = new FireworkCanvas(new byte[AREA], "");
	private final byte[] pixels;
	private final int[] cells;
	private final String encoded;
	private final int mask;

	private FireworkCanvas(byte[] pixels, String encoded) {
		this.pixels = pixels;
		this.encoded = encoded;
		int count = 0;
		int colors = 0;
		for (byte ink : pixels) {
			if (ink < 0 || ink > 16) throw new IllegalArgumentException("Invalid ink");
			if (ink != 0) {
				count++;
				colors |= 1 << (ink - 1);
			}
		}
		mask = colors;
		cells = new int[count];
		for (int i = 0, pos = 0; i < pixels.length; i++) {
			if (pixels[i] != 0) {
				cells[pos++] = i;
			}
		}
	}

	public static FireworkCanvas of(byte[] pixels) {
		if (pixels.length != AREA) throw new IllegalArgumentException("Invalid canvas size");
		Deflater encoder = new Deflater(Deflater.BEST_SPEED);
		try {
			encoder.setInput(pixels);
			encoder.finish();
			byte[] buffer = new byte[AREA + 128];
			int end = encoder.deflate(buffer);
			if (!encoder.finished()) throw new IllegalArgumentException("Canvas overflow");
			String data = Base64.getEncoder().encodeToString(Arrays.copyOf(buffer, end));
			return new FireworkCanvas(pixels.clone(), data);
		} finally {
			encoder.end();
		}
	}

	public static FireworkCanvas decode(String data) {
		if (data.isEmpty()) return EMPTY;
		if (data.length() > 22016) throw new IllegalArgumentException("Canvas overflow");
		Inflater decoder = new Inflater();
		try {
			decoder.setInput(Base64.getDecoder().decode(data));
			byte[] pixels = new byte[AREA + 1];
			if (decoder.inflate(pixels) != AREA || !decoder.finished() || decoder.getRemaining() != 0) {
				throw new IllegalArgumentException("Incomplete canvas");
			}
			return new FireworkCanvas(Arrays.copyOf(pixels, AREA), data);
		} catch (DataFormatException invalid) {
			throw new IllegalArgumentException("Invalid canvas", invalid);
		} finally {
			decoder.end();
		}
	}

	public String encode() {
		return encoded;
	}

	public byte[] copy() {
		return pixels.clone();
	}

	public int colors() {
		return mask;
	}

	public int size() {
		return cells.length;
	}

	public int cell(int index) {
		return cells[index % cells.length];
	}

	public int dye(int index) {
		return pixels[cell(index)] - 1;
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof FireworkCanvas canvas && Arrays.equals(pixels, canvas.pixels);
	}

	@Override
	public int hashCode() {
		return Arrays.hashCode(pixels);
	}
}
