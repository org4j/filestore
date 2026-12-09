package io.github.org4j.filestore.config;

import io.github.org4j.filestore.constant.FileStoreConstants;
import io.github.org4j.filestore.property.FileStoreProperties;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import software.amazon.awssdk.awscore.exception.AwsServiceException;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.s3.S3Client;

public class FileStoreHealthIndicator implements HealthIndicator {

  private final S3Client s3;
  private final FileStoreProperties properties;

  public FileStoreHealthIndicator(S3Client s3, FileStoreProperties properties) {
    this.s3 = s3;
    this.properties = properties;
  }

  @Override
  public Health health() {
    Map<String, String> failed = new LinkedHashMap<>();
    for (String name : properties.buckets().keySet()) {
      try {
        s3.headBucket(
            head ->
                head.bucket(name)
                    .overrideConfiguration(
                        timeout -> timeout.apiCallTimeout(FileStoreConstants.HEALTH_CALL_TIMEOUT)));
      } catch (AwsServiceException e) {
        String code = e.awsErrorDetails() == null ? null : e.awsErrorDetails().errorCode();
        failed.put(name, code != null ? code : String.valueOf(e.statusCode()));
      } catch (SdkException e) {
        failed.put(name, e.getClass().getSimpleName());
      }
    }
    return failed.isEmpty() ? Health.up().build() : Health.down().withDetails(failed).build();
  }
}
