package uk.gov.justice.digital.hmpps.assessrisksandneedshandoverservice.e2e.oasys

import com.fasterxml.jackson.annotation.JsonInclude
import java.util.UUID

@JsonInclude(JsonInclude.Include.NON_NULL)
open class OasysVersionedEntityResponse(
  open var sanAssessmentId: UUID,
  open var sanAssessmentVersion: Long,
  open var sentencePlanId: UUID,
  open var sentencePlanVersion: Long,
)
