package io.github.org4j.filestore;

import java.util.LinkedHashMap;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import software.amazon.awssdk.awscore.exception.AwsServiceException;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.s3.S3Client;

class FileStoreHealthIndicator implements HealthIndicator {

  private final S3Client s3;
  private final FileStoreProperties properties;

  FileStoreHealthIndicator(S3Client s3, FileStoreProperties properties) {
    this.s3 = s3;
    this.properties = properties;
  }

  @Override
  public Health health() {
    LinkedHashMap<String, String> failed = new LinkedHashMap<String, String>();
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
