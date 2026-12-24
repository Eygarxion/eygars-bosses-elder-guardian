<p align="center"><img src="docs/logo.png" width="256" alt="Eygar's Bosses - Elder Guardian logosu"></p>

# Eygar's Bosses - Elder Guardian

Minecraft 1.21.1 için vanilla Kadim Gardiyan'ı oyun sonu boss savaşına dönüştüren bir NeoForge modu.
Üç bağımsız Eygar's Bosses modundan biridir; diğerlerine ihtiyaç duymaz.

[English](README.md) · [Değişiklikler](CHANGELOG.md)

## Oyun İçi Görüntü

<p align="center"><img src="docs/screenshot.png" width="800" alt="Arenasının prizmarin sütunları arasında yüzen Kadim Gardiyan"></p>
<p align="center"><em>Yeniden tasarlanan Kadim Gardiyan, su altındaki anıt arenasında.</em></p>

## Özellikler

- 512 can (ayarlanabilir), kendi hareketli modeli ve hitboxları olan zırhlı ve pençeli tek bir boss.
- Baştan yapılmış okyanus anıtı (yalnızca yeni anıtlar): içi her seferinde farklı bir labirent olan bir tapınak, kubbesinin altındaki salonda sekiz altın blok, çıkmaz odalarda süngerler ve en altta bossun su dolu odası. Çevresindeki deniz tabanına uyar; doğal dünya oluşumu yapıya zarar veremez.
- Anıtta doğal olarak doğar; komutla veya spawn yumurtasıyla çağrıldığında çağrıldığı yeri arena kabul eder.
- Üç boyutta yüzer; pençe savurmaları, kuyruk darbesi, dönen gidiş-dönüş atılması, yelpaze gibi açılan dört büyük trident ve göz ışını.
- Tek gözü ne geleceğini belli eder: ışın hazırlanırken iyice açılır, ateşlenince kısılır. Işın ve ultiden önce zırhın aralarında altın rengi ışık toplanır.
- On saniyelik ulti: bir küre açıktaki herkese kilitlenir, yalnızca siper (sütunlar) korur.
- Çözülerek yok olan bir ölüm; normal ganimetin yanında her zaman bir tane düz, tam dayanıklı trident düşürür.
- Kendi boss barı; isim etiketiyle adlandırılan gardiyanda da çalışır.

Yalnızca Kadim Gardiyan değişir. Diğer Eygar's Bosses modları kurulu değilse diğer bosslar ve yapıları vanilla kalır.

## Gereksinimler

| | Sürüm |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.150 veya üstü (21.1.268 ile derlendi) |
| GeckoLib | 1.21.1 için 4.9 veya üstü (4.9.6 ile derlendi) |
| Java | 21 |

Mod hem sunucuda hem istemcilerde kurulu olmalıdır.

## Kurulum

1. Minecraft 1.21.1 için NeoForge 21.1.x kurun.
2. GeckoLib'i ve `eygars_elder_guardian-neoforge-1.21.1-<sürüm>.jar` dosyasını `mods` klasörüne koyun.

## Uyumluluk

- Tek başına veya diğer Eygar's Bosses modlarıyla (Ender Dragon, Wither, Elder Guardian) her birleşimde çalışır.
- Eski birleşik *Return to New Bosses* moduyla **birlikte kurmayın**: ikisi de aynı bossu değiştirir. 1.0.1 sürümünden beri NeoForge çökmek yerine açılışta durur ve çakışmayı gösterir.
- Kadim Gardiyan'ın yapay zekâsını veya çizimini değiştiren başka modlar büyük olasılıkla çakışır.
- *Dead Meridian* kuruluyken gardiyan normal oynanışta bulunamaz, o mod okyanus anıtlarını kapatır. Komutla yine çağrılabilir.

## Return to New Bosses'tan geçiş

Önce dünyanın ve `config` klasörünün yedeğini alın.

1. `returntonewbosses-neoforge-1.21.1-*.jar` dosyasını `mods` klasöründen kaldırın.
2. İstediğiniz Eygar's Bosses modlarını ekleyin.
3. Eski moddaki `guardian_trident` varlığı bu moda otomatik eşlenir. Eski modla kaydedilmiş bir Kadim Gardiyan arenasını korur (`Rtnb*` kayıt anahtarları aynen okunur) ve eski modun oluşturduğu anıtlar çalışmaya devam eder.
4. Ayarlar artık `config/eygars_elder_guardian-common.toml` dosyasından okunur. Değiştirdiğiniz değerleri korumak için `config/returntonewbosses-common.toml` dosyasındaki `general.animatedHitboxes`, `general.targetCreative` değerlerini ve `elderGuardian` bölümünü (`spikeRadius` kullanılmıyordu ve kaldırıldı) yeni dosyaya kopyalayın; anahtar adları değişmedi. Değiştirilmemiş değerler için bir şey yapmanız gerekmez.
5. Test komutları `/rted` ve `/rtnb` yerine artık `/eygarsbosses guardian action <name>` altındadır.

Dünya ilk açıldığında NeoForge `returntonewbosses` modunun eksik olduğunu bildirir; bu beklenen bir durumdur.
Önceden oluşturulmuş yapılar olduğu gibi kalır; yeni arazi bu modla oluşturulur.

## Ayarlar

Tüm oynanış değerleri (can, hasar, menziller, ulti) `config/eygars_elder_guardian-common.toml` dosyasındadır. Oyun içinde: *Modlar* → *Eygar's Bosses - Elder Guardian* → *Yapılandırma* (Türkçe ve İngilizce).

## Komutlar

Operatörler (yetki seviyesi 2): `/eygarsbosses guardian action <name>`

## Derleme

```
./gradlew build
```

ModDevGradle Minecraft, NeoForge ve GeckoLib'i indirir; jar `build/libs/` klasörüne yazılır. Java 21 gerekir.

Kurulu bir oyuna karşı, çevrimdışı (NeoForge yamalı istemci jar'ı, NeoForge universal jar'ı, GeckoLib ve oyun kütüphaneleri):

```
./gradlew build -Plocal_mc_dir=<oyun jar'larının klasörü> -Plocal_libs_dir=<kütüphanelerin klasörü>
```

## Yapay zekâ desteği

Bu mod bir yapay zekâ asistanının (Anthropic'in Claude'u) yoğun desteğiyle yazıldı: kodun, modellerin ve animasyonların
büyük kısmı yazarın yönlendirmesiyle asistan tarafından üretildi; savaşları geliştirme sırasında yazar oyunda denedi.
Bu sürümdeki üç moda ayırma ve kod incelemesi de asistanla yapıldı.

## Lisans

`META-INF/neoforge.mods.toml` dosyasında belirtildiği gibi tüm hakları saklıdır. GeckoLib kendi lisansı olan ayrı bir moddur
ve pakete dahil değildir. Kod, Mojang'ın resmî eşlemeleriyle Minecraft'a karşı derlenir; bu eşlemeler Mojang'ın lisansına tabidir.
