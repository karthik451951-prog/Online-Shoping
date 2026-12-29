package com.shopsphere.product.config;

import com.shopsphere.product.entity.Product;
import com.shopsphere.product.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.List;

/**
 * Seeds sample catalogue data into an empty productdb during development.
 * Disabled in tests and controllable via app.seed.enabled=false.
 */
@Configuration
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class ProductDataSeeder {

    private static final Logger log = LoggerFactory.getLogger(ProductDataSeeder.class);

    @Bean
    CommandLineRunner seedProducts(ProductRepository productRepository) {
        return args -> {
            if (productRepository.count() > 0) {
                return;
            }
            List<Product> samples = List.of(
                    new Product("AeroPro Wireless ANC Headphones",
                            "Adaptive noise-cancelling over-ear headphones with 40-hour battery life, spatial audio, and multipoint Bluetooth 5.3 connectivity.",
                            "Electronics", "SoundCraft", new BigDecimal("7999.00"), 34,
                            "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=800&q=80", true),
                    new Product("LumenX 4K UltraSharp Monitor 27\"",
                            "IPS 4K UHD creator monitor with 99% sRGB coverage, USB-C 90W power delivery, and ultra-thin bezel design.",
                            "Electronics", "LumenX", new BigDecimal("28499.00"), 14,
                            "https://images.unsplash.com/photo-1527443224154-c4a3942d3acf?auto=format&fit=crop&w=800&q=80", true),
                    new Product("PulseFit Smart Watch Series 5",
                            "AMOLED always-on display, GPS tracking, SpO2 & heart-rate monitoring, 5ATM water resistance, and 7-day battery.",
                            "Electronics", "PulseFit", new BigDecimal("5499.00"), 48,
                            "https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=800&q=80", true),
                    new Product("KeyForge Mechanical Keyboard 75%",
                            "Hot-swappable gasket-mounted wireless mechanical keyboard with tactile switches, PBT keycaps, and warm white backlight.",
                            "Electronics", "KeyForge", new BigDecimal("6299.00"), 22,
                            "https://images.unsplash.com/photo-1587829741301-dc798b83add3?auto=format&fit=crop&w=800&q=80", true),
                    new Product("CloudStride Running Sneakers",
                            "Breathable engineered-mesh upper with responsive dual-density foam midsole built for daily distance runs and city comfort.",
                            "Fashion", "CloudStride", new BigDecimal("4299.00"), 40,
                            "https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=800&q=80", true),
                    new Product("Nordic Linen Relaxed Overshirt",
                            "100% European breathable linen overshirt tailored for year-round layering with natural corozo nut buttons.",
                            "Fashion", "Nordic Loom", new BigDecimal("2799.00"), 55,
                            "https://images.unsplash.com/photo-1596755094514-f87e34085b2c?auto=format&fit=crop&w=800&q=80", true),
                    new Product("Verona Full-Grain Leather Backpack",
                            "Minimalist 18L commuter backpack fitting up to a 16-inch laptop with padded shoulder straps and hidden passport pocket.",
                            "Fashion", "Verona", new BigDecimal("6899.00"), 9,
                            "https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=800&q=80", true),
                    new Product("Polaris Polarized Aviator Sunglasses",
                            "Lightweight titanium frame with UV400 polarized gradient lenses and microfiber travel case included.",
                            "Fashion", "Polaris", new BigDecimal("1999.00"), 60,
                            "https://images.unsplash.com/photo-1572635196237-14b3f281503f?auto=format&fit=crop&w=800&q=80", true),
                    new Product("BaristaPro Espresso Maker",
                            "15-bar stainless steel espresso machine with built-in steam wand, precision PID temperature control, and cup warmer.",
                            "Home & Living", "BrewHaus", new BigDecimal("16499.00"), 7,
                            "https://images.unsplash.com/photo-1517668808822-9ebb02f2a0e6?auto=format&fit=crop&w=800&q=80", true),
                    new Product("Terra Ceramic Pour-Over Coffee Set",
                            "Hand-glazed stoneware dripper, glass carafe, and two matching insulated tasting mugs in matte sand finish.",
                            "Home & Living", "TerraStudio", new BigDecimal("2499.00"), 31,
                            "https://images.unsplash.com/photo-1495474472287-4d71bcdd2085?auto=format&fit=crop&w=800&q=80", true),
                    new Product("Aura Minimalist Desk Lamp",
                            "Stepless dimming architectural LED desk lamp with adjustable color temperature (2700K-6000K) and USB charging port.",
                            "Home & Living", "AuraLight", new BigDecimal("3199.00"), 26,
                            "https://images.unsplash.com/photo-1507473885765-e6ed057f782c?auto=format&fit=crop&w=800&q=80", true),
                    new Product("ZenFlow Cork Yoga Mat 6mm",
                            "Eco-friendly antimicrobial cork surface with natural tree-rubber base for superior wet and dry grip during practice.",
                            "Sports & Fitness", "ZenFlow", new BigDecimal("2199.00"), 6,
                            "https://images.unsplash.com/photo-1601925260368-ae2f83cf8b7f?auto=format&fit=crop&w=800&q=80", true),
                    new Product("Botanica Hydrating Vitamin C Serum",
                            "15% stabilized Vitamin C with hyaluronic acid and niacinamide for daily brightening and antioxidant protection.",
                            "Beauty & Care", "Botanica", new BigDecimal("1299.00"), 72,
                            "https://images.unsplash.com/photo-1620916566398-39f1143ab7be?auto=format&fit=crop&w=800&q=80", true),
                    new Product("Atomic Design Systems (Hardcover)",
                            "Practical field guide to designing scalable web interfaces, clean component APIs, and accessible visual hierarchies.",
                            "Books", "ShopSphere Press", new BigDecimal("899.00"), 45,
                            "https://images.unsplash.com/photo-1544716278-ca5e3f4abd8c?auto=format&fit=crop&w=800&q=80", true),
                    new Product("PeakTrail Insulated Flask 1L",
                            "Double-wall vacuum stainless steel bottle keeping drinks icy cold for 24 hours or piping hot for 12 hours.",
                            "Sports & Fitness", "PeakTrail", new BigDecimal("1199.00"), 88,
                            "https://images.unsplash.com/photo-1602143407151-7111542de6e8?auto=format&fit=crop&w=800&q=80", true),
                    new Product("StudioCast USB Condenser Microphone",
                            "Plug-and-play cardioid studio mic with tap-to-mute sensor, gain dial, and zero-latency headphone monitoring.",
                            "Electronics", "SoundCraft", new BigDecimal("4999.00"), 19,
                            "https://images.unsplash.com/photo-1590602847861-f357a9332bbc?auto=format&fit=crop&w=800&q=80", true)
            );
            productRepository.saveAll(samples);
            log.info("Seeded {} sample products into productdb.", samples.size());
        };
    }
}
