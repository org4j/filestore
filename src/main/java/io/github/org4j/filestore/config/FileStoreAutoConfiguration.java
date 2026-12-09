package io.github.org4j.filestore.config;

import io.github.org4j.filestore.FileStore;
import io.github.org4j.filestore.constant.FileStoreConstants;
import io.github.org4j.filestore.property.FileStoreProperties;
import java.net.URI;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.S3Exception;

@AutoConfiguration
@ConditionalOnProperty(prefix = FileStoreConstants.PROPERTIES_PREFIX, name = "storage.endpoint")
@EnableConfigurationProperties(FileStoreProperties.class)
public class FileStoreAutoConfiguration {

  @Bean(destroyMethod = "close")
  @ConditionalOnMissingBean
  S3Client s3Client(FileStoreProperties properties) {
    FileStoreProperties.Storage storage = properties.storage();
    return S3Client.builder()
        .endpointOverride(URI.create(storage.endpoint()))
        .region(Region.of(storage.region()))
        .credentialsProvider(credentials(storage))
        .overrideConfiguration(
            timeouts ->
                timeouts
                    .apiCallTimeout(storage.apiCallTimeout())
                    .apiCallAttemptTimeout(storage.apiCallAttemptTimeout()))
        // S3-compatible stores (SeaweedFS, MinIO) read plain uploads best: no aws-chunked framing,
        // checksums only where the API requires them.
        .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
        .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
        .serviceConfiguration(
            S3Configuration.builder()
                .pathStyleAccessEnabled(storage.pathStyle())
                .chunkedEncodingEnabled(false)
                .build())
        .build();
  }

  @Bean
  @ConditionalOnMissingBean
  FileStore fileStore(S3Client s3, FileStoreProperties properties) {
    checkBuckets(s3, properties);
    return new FileStore(s3, properties);
  }

  private static void checkBuckets(S3Client s3, FileStoreProperties properties) {
    for (String name : properties.buckets().keySet()) {
      try {
        s3.headBucket(head -> head.bucket(name));
      } catch (NoSuchBucketException e) {
        throw new IllegalStateException(FileStoreConstants.BUCKET_MISSING.formatted(name), e);
      } catch (S3Exception e) {
        String message =
            e.statusCode() == HttpStatus.NOT_FOUND.value()
                ? FileStoreConstants.BUCKET_MISSING
                : FileStoreConstants.BUCKET_UNREADABLE;
        throw new IllegalStateException(message.formatted(name), e);
      } catch (SdkException e) {
        throw new IllegalStateException(FileStoreConstants.BUCKET_UNCHECKED.formatted(name), e);
      }
    }
  }

  private static AwsCredentialsProvider credentials(FileStoreProperties.Storage storage) {
    if (storage.credentials() == FileStoreProperties.Storage.Credentials.DEFAULT_CHAIN) {
      return DefaultCredentialsProvider.builder().build();
    }
    return StaticCredentialsProvider.create(
        AwsBasicCredentials.create(storage.accessKey(), storage.secretKey()));
  }

  // A class of its own: a method returning HealthIndicator here would fail to load without the
  // actuator.
  @Configuration(proxyBeanMethods = false)
  @ConditionalOnClass(HealthIndicator.class)
  static class Health {

    @Bean
    @ConditionalOnMissingBean(name = FileStoreConstants.HEALTH_INDICATOR_BEAN)
    HealthIndicator fileStoreHealthIndicator(S3Client s3, FileStoreProperties properties) {
      return new FileStoreHealthIndicator(s3, properties);
    }
  }
}
