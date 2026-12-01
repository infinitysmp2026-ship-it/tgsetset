package com.pixygaming.handcombat.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Loads a JSON settings file, creating it or filling in new options as needed. */
public final class JsonConfigFile {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	/**
	 * @param value   the loaded settings, or defaults if loading failed
	 * @param problem a human readable error, or {@code null}
	 */
	public record Result<T>(T value, String problem) {
	}

	private JsonConfigFile() {
	}

	/**
	 * Reads {@code path}. A missing file is created. A broken file is left untouched so the user can
	 * fix it, and defaults are used instead.
	 */
	public static <T> Result<T> load(Path path, Class<T> type, Supplier<T> defaults, Consumer<T> sanitize) {
		T value = null;
		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
				value = GSON.fromJson(reader, type);
			} catch (IOException | JsonParseException e) {
				T fallback = defaults.get();
				sanitize.accept(fallback);
				return new Result<>(fallback, "Could not read " + path.getFileName() + ": " + e.getMessage());
			}
		}
		if (value == null) {
			value = defaults.get();
		}
		sanitize.accept(value);
		return new Result<>(value, save(path, value));
	}

	/** @return an error message, or {@code null} on success */
	public static <T> String save(Path path, T value) {
		try {
			Path parent = path.getParent();
			if (parent != null) {
				Files.createDirectories(parent);
			}
			try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
				GSON.toJson(value, writer);
			}
			return null;
		} catch (IOException e) {
			return "Could not write " + path.getFileName() + ": " + e.getMessage();
		}
	}
}
