package com.mentalfrostbyte.tools;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Merges the Sigma payload (classes and assets) into the official 26.4.1
 * client jar and injects small entry hooks into vanilla classes.
 *
 * <p>The vanilla client jar and its libraries are not part of this repository.
 * This tool is run by the Gradle patchClient task after prepareMinecraft has
 * downloaded the official client into .direct/.</p>
 */
public final class Patcher {
	private static final String HOOKS = "com/mentalfrostbyte/jello/migration/SigmaHooks";
	private static final String TITLE_SCREEN = "net/minecraft/client/gui/screens/TitleScreen.class";
	private static final String MINECRAFT = "net/minecraft/client/Minecraft.class";
	private static final String HUD = "net/minecraft/client/gui/Hud.class";
	private static final String LOADING_OVERLAY = "net/minecraft/client/gui/screens/LoadingOverlay.class";
	private static final String FRAMERATE_LIMIT_TRACKER =
			"com/mojang/blaze3d/platform/FramerateLimitTracker.class";

	private Patcher() {
	}

	public static void main(String[] args) throws Exception {
		Map<String, String> options = parseArgs(args);
		Path clientJar = Paths.get(required(options, "client")).toAbsolutePath();
		Path payloadJar = Paths.get(required(options, "payload")).toAbsolutePath();
		Path outputJar = Paths.get(required(options, "output")).toAbsolutePath();

		if (!Files.isRegularFile(clientJar)) {
			throw new IOException("Official client jar not found: " + clientJar);
		}
		if (!Files.isRegularFile(payloadJar)) {
			throw new IOException("Sigma payload jar not found: " + payloadJar);
		}

		Map<String, byte[]> payload = readPayload(payloadJar);
		if (!payload.containsKey("com/mentalfrostbyte/jello/migration/SigmaHooks.class")) {
			throw new IOException("Sigma payload does not contain the hook class");
		}

		Map<String, byte[]> targetClasses = readClasses(clientJar, TITLE_SCREEN, MINECRAFT, HUD, LOADING_OVERLAY,
				FRAMERATE_LIMIT_TRACKER);
		byte[] patchedTitleScreen = patchStart(targetClasses.get(TITLE_SCREEN),
				"net/minecraft/client/gui/screens/TitleScreen", "init", "()V", "markTitleScreen", "()V", false);
		byte[] patchedMinecraft = patchStart(targetClasses.get(MINECRAFT),
				"net/minecraft/client/Minecraft", "tick", "()V", "onClientTick", "(Lnet/minecraft/client/Minecraft;)V", true);
		patchedMinecraft = patchStringReturns(patchedMinecraft, "net/minecraft/client/Minecraft",
				"createTitle", "()Ljava/lang/String;", "rewriteWindowTitle");
		byte[] patchedHud = patchBeforeReturns(targetClasses.get(HUD),
				"net/minecraft/client/gui/Hud", "extractRenderState", "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
				"renderHud", "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", 1);
		byte[] patchedLoadingOverlay = patchStartPassingArgument(targetClasses.get(LOADING_OVERLAY),
				"net/minecraft/client/gui/screens/LoadingOverlay", "registerTextures",
				"(Lnet/minecraft/client/renderer/texture/TextureManager;)V", "registerLoadingTextures",
				"(Lnet/minecraft/client/renderer/texture/TextureManager;)V", 0);
		patchedLoadingOverlay = patchBeforeReturns(patchedLoadingOverlay,
				"net/minecraft/client/gui/screens/LoadingOverlay", "extractRenderState",
				"(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", "renderLoadingOverlay",
				"(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", 1);
		byte[] patchedFramerateLimitTracker = patchIntReturnsWithReceiver(
				targetClasses.get(FRAMERATE_LIMIT_TRACKER),
				"com/mojang/blaze3d/platform/FramerateLimitTracker", "getFramerateLimit", "()I",
				"adjustMainMenuFramerateLimit",
				"(ILcom/mojang/blaze3d/platform/FramerateLimitTracker;)I");

		Files.createDirectories(outputJar.getParent());
		Files.copy(clientJar, outputJar, StandardCopyOption.REPLACE_EXISTING);
		try (FileSystem zip = FileSystems.newFileSystem(URI.create("jar:" + outputJar.toUri()), Map.of())) {
			stripJarSignatures(zip);
			for (Map.Entry<String, byte[]> entry : payload.entrySet()) {
				Path destination = zip.getPath("/" + entry.getKey());
				if (destination.getParent() != null) {
					Files.createDirectories(destination.getParent());
				}
				Files.write(destination, entry.getValue());
			}
			writeClass(zip, TITLE_SCREEN, patchedTitleScreen);
			writeClass(zip, MINECRAFT, patchedMinecraft);
			writeClass(zip, HUD, patchedHud);
			writeClass(zip, LOADING_OVERLAY, patchedLoadingOverlay);
			writeClass(zip, FRAMERATE_LIMIT_TRACKER, patchedFramerateLimitTracker);
		}

		System.out.println("Patched " + outputJar);
		System.out.println("  merged " + payload.size() + " Sigma payload entries");
		System.out.println("  hooks: TitleScreen.init, Minecraft.tick, Minecraft.createTitle, "
				+ "Hud.extractRenderState, LoadingOverlay.registerTextures/extractRenderState, "
				+ "FramerateLimitTracker.getFramerateLimit");
	}

	private static Map<String, byte[]> readPayload(Path payloadJar) throws IOException {
		Map<String, byte[]> payload = new LinkedHashMap<>();
		try (ZipFile zip = new ZipFile(payloadJar.toFile())) {
			Enumeration<? extends ZipEntry> entries = zip.entries();
			while (entries.hasMoreElements()) {
				ZipEntry entry = entries.nextElement();
				if (entry.isDirectory()) {
					continue;
				}
				// Never replace the official client's manifest; Gradle's default
				// payload manifest describes the payload jar itself.
				if (entry.getName().equalsIgnoreCase("META-INF/MANIFEST.MF")) {
					continue;
				}
				try (InputStream input = zip.getInputStream(entry)) {
					payload.put(entry.getName(), input.readAllBytes());
				}
			}
		}
		return payload;
	}

	private static Map<String, byte[]> readClasses(Path clientJar, String... classNames) throws IOException {
		Map<String, byte[]> classes = new LinkedHashMap<>();
		try (ZipFile zip = new ZipFile(clientJar.toFile())) {
			for (String className : classNames) {
				ZipEntry entry = zip.getEntry(className);
				if (entry == null) {
					throw new IOException("Expected vanilla class is missing: " + className);
				}
				try (InputStream input = zip.getInputStream(entry)) {
					classes.put(className, input.readAllBytes());
				}
			}
		}
		return classes;
	}

	/**
	 * Inserts a hook at the beginning of a void method. When {@code loadThis} is
	 * true the method's receiver (local 0) is passed as the single argument.
	 */
	private static byte[] patchStart(byte[] original, String className, String methodName, String methodDescriptor,
			String hookName, String hookDescriptor, boolean loadThis) throws IOException {
		ClassNode classNode = readClassNode(original, className);
		MethodNode method = findMethod(classNode, methodName, methodDescriptor);
		if (method == null) {
			throw new IOException(className + "." + methodName + methodDescriptor + " was not found");
		}
		InsnList injection = new InsnList();
		if (loadThis) {
			injection.add(new VarInsnNode(Opcodes.ALOAD, 0));
		}
		injection.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, hookName, hookDescriptor, false));
		method.instructions.insert(injection);
		return writeClassNode(classNode);
	}

	/**
	 * Inserts a hook at the beginning of a method, passing the local variable at
	 * {@code argumentIndex}. For a static method this is its first argument; for
	 * an instance method index 1 is its first argument.
	 */
	private static byte[] patchStartPassingArgument(byte[] original, String className, String methodName,
			String methodDescriptor, String hookName, String hookDescriptor, int argumentIndex) throws IOException {
		ClassNode classNode = readClassNode(original, className);
		MethodNode method = findMethod(classNode, methodName, methodDescriptor);
		if (method == null) {
			throw new IOException(className + "." + methodName + methodDescriptor + " was not found");
		}
		InsnList injection = new InsnList();
		injection.add(new VarInsnNode(Opcodes.ALOAD, argumentIndex));
		injection.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, hookName, hookDescriptor, false));
		method.instructions.insert(injection);
		return writeClassNode(classNode);
	}

	/**
	 * Inserts a static {@code (String)->String} transform before every ARETURN of
	 * a String-returning method. The returned value on the operand stack is
	 * consumed and replaced by the hook result.
	 */
	private static byte[] patchStringReturns(byte[] original, String className, String methodName,
			String methodDescriptor, String hookName) throws IOException {
		ClassNode classNode = readClassNode(original, className);
		MethodNode method = findMethod(classNode, methodName, methodDescriptor);
		if (method == null) {
			throw new IOException(className + "." + methodName + methodDescriptor + " was not found");
		}
		List<AbstractInsnNode> returns = new ArrayList<>();
		for (AbstractInsnNode instruction : method.instructions.toArray()) {
			if (instruction.getOpcode() == Opcodes.ARETURN) {
				returns.add(instruction);
			}
		}
		if (returns.isEmpty()) {
			throw new IOException(className + "." + methodName + methodDescriptor + " has no ARETURN");
		}
		for (AbstractInsnNode instruction : returns) {
			InsnList injection = new InsnList();
			injection.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, hookName,
					"(Ljava/lang/String;)Ljava/lang/String;", false));
			method.instructions.insertBefore(instruction, injection);
		}
		return writeClassNode(classNode);
	}

	/**
	 * Replaces every int return value of an instance method with
	 * {@code hook(value, this)}. The hook can inspect the method's state and
	 * either return the original value or a replacement.
	 */
	private static byte[] patchIntReturnsWithReceiver(byte[] original, String className, String methodName,
			String methodDescriptor, String hookName, String hookDescriptor) throws IOException {
		ClassNode classNode = readClassNode(original, className);
		MethodNode method = findMethod(classNode, methodName, methodDescriptor);
		if (method == null) {
			throw new IOException(className + "." + methodName + methodDescriptor + " was not found");
		}
		List<AbstractInsnNode> returns = new ArrayList<>();
		for (AbstractInsnNode instruction : method.instructions.toArray()) {
			if (instruction.getOpcode() == Opcodes.IRETURN) {
				returns.add(instruction);
			}
		}
		if (returns.isEmpty()) {
			throw new IOException(className + "." + methodName + methodDescriptor + " has no IRETURN");
		}
		for (AbstractInsnNode instruction : returns) {
			InsnList injection = new InsnList();
			// The return value is already on the operand stack: [value, this].
			injection.add(new VarInsnNode(Opcodes.ALOAD, 0));
			injection.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, hookName, hookDescriptor, false));
			method.instructions.insertBefore(instruction, injection);
		}
		return writeClassNode(classNode);
	}

	/**
	 * Inserts a hook immediately before every RETURN in a void method, passing the
	 * argument at {@code argumentIndex}. This is used to render Sigma HUD visuals
	 * after all vanilla HUD layers have built their render state.
	 */
	private static byte[] patchBeforeReturns(byte[] original, String className, String methodName,
			String methodDescriptor, String hookName, String hookDescriptor, int argumentIndex) throws IOException {
		ClassNode classNode = readClassNode(original, className);
		MethodNode method = findMethod(classNode, methodName, methodDescriptor);
		if (method == null) {
			throw new IOException(className + "." + methodName + methodDescriptor + " was not found");
		}
		List<AbstractInsnNode> returns = new ArrayList<>();
		for (AbstractInsnNode instruction : method.instructions.toArray()) {
			if (instruction.getOpcode() == Opcodes.RETURN) {
				returns.add(instruction);
			}
		}
		if (returns.isEmpty()) {
			throw new IOException(className + "." + methodName + methodDescriptor + " has no RETURN");
		}
		for (AbstractInsnNode instruction : returns) {
			InsnList injection = new InsnList();
			injection.add(new VarInsnNode(Opcodes.ALOAD, argumentIndex));
			injection.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, hookName, hookDescriptor, false));
			method.instructions.insertBefore(instruction, injection);
		}
		return writeClassNode(classNode);
	}

	private static ClassNode readClassNode(byte[] original, String className) {
		ClassNode classNode = new ClassNode();
		new ClassReader(original).accept(classNode, 0);
		if (!classNode.name.equals(className.replace(".class", ""))) {
			throw new IllegalStateException("Unexpected class " + classNode.name + " for " + className);
		}
		return classNode;
	}

	private static MethodNode findMethod(ClassNode classNode, String name, String descriptor) {
		for (MethodNode method : classNode.methods) {
			if (method.name.equals(name) && method.desc.equals(descriptor)) {
				return method;
			}
		}
		return null;
	}

	private static byte[] writeClassNode(ClassNode classNode) {
		// COMPUTE_MAXS updates the stack size for the injected calls while preserving
		// the original StackMapTable frames. The inserted code introduces no new
		// branch targets, so the existing frames remain valid.
		ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
		classNode.accept(writer);
		return writer.toByteArray();
	}

	/**
	 * The official Mojang client jar is signed (META-INF/MOJANGCS.SF/.RSA) and its
	 * manifest carries SHA-384 digests for every entry. Any direct modification
	 * would make Java's JarVerifier reject the classes at boot. A locally modified
	 * client has to be unsigned, so remove the signature files and keep only the
	 * main attributes of the manifest.
	 */
	private static void stripJarSignatures(FileSystem zip) throws IOException {
		Path metaInf = zip.getPath("/META-INF");
		if (Files.isDirectory(metaInf)) {
			try (java.util.stream.Stream<Path> entries = Files.list(metaInf)) {
				for (Path entry : entries.toList()) {
					String name = entry.getFileName().toString().toUpperCase(java.util.Locale.ROOT);
					if (name.endsWith(".SF") || name.endsWith(".RSA") || name.endsWith(".DSA")
							|| name.endsWith(".EC")) {
						Files.deleteIfExists(entry);
					}
				}
			}
		}

		Path manifestPath = zip.getPath("/META-INF/MANIFEST.MF");
		if (Files.isRegularFile(manifestPath)) {
			String manifest = Files.readString(manifestPath, java.nio.charset.StandardCharsets.UTF_8);
			int separator = manifest.indexOf("\r\n\r\n");
			int separatorLength = 4;
			if (separator < 0) {
				separator = manifest.indexOf("\n\n");
				separatorLength = 2;
			}
			String mainAttributes = separator < 0 ? manifest : manifest.substring(0, separator);
			Files.writeString(manifestPath, mainAttributes + "\r\n\r\n", java.nio.charset.StandardCharsets.UTF_8);
		}
	}

	private static void writeClass(FileSystem zip, String className, byte[] bytes) throws IOException {
		Path destination = zip.getPath("/" + className);
		if (destination.getParent() != null) {
			Files.createDirectories(destination.getParent());
		}
		Files.write(destination, bytes);
	}

	private static Map<String, String> parseArgs(String[] args) {
		Map<String, String> options = new LinkedHashMap<>();
		for (int index = 0; index < args.length - 1; index++) {
			if ("--client".equals(args[index]) || "--payload".equals(args[index]) || "--output".equals(args[index])) {
				options.put(args[index].substring(2), args[++index]);
			} else {
				throw new IllegalArgumentException("Unknown argument: " + args[index]);
			}
		}
		return options;
	}

	private static String required(Map<String, String> options, String name) {
		String value = options.get(name);
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException("Missing --" + name);
		}
		return value;
	}
}
