package com.ecosphere.desktop;

import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.world.Biome;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Demonstrates encapsulation by isolating PNG export from the pure simulation module. */
public final class TerrainPreview {
    private static final int SIZE = 1024;

    private TerrainPreview() { }

    /** Writes build/terrain-preview.png; accepts an optional long seed (default 42). */
    public static void main(String[] args) throws IOException {
        if (args.length > 1) { throw new IllegalArgumentException("Usage: TerrainPreview [seed]"); }
        long seed = args.length == 0 ? 42L : Long.parseLong(args[0]);
        TerrainGenerator generator = new TerrainGenerator(seed);
        BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                Biome biome = generator.tileAt(x, y).biome();
                image.setRGB(x, y, (biome.red() << 16) | (biome.green() << 8) | biome.blue());
            }
        }
        Path output = Path.of("build", "terrain-preview.png");
        Files.createDirectories(output.getParent());
        if (!ImageIO.write(image, "png", output.toFile())) {
            throw new IOException("No PNG writer available");
        }
        System.out.println("Terrain preview (seed " + seed + "): " + output.toAbsolutePath());
    }
}
