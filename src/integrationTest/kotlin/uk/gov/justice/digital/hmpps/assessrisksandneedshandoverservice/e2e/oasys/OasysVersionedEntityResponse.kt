package uk.gov.justice.digital.hmpps.assessrisksandneedshandoverservice.e2e.oasys

import com.fasterxml.jackson.annotation.JsonInclude
import java.util.UUID

@JsonInclude(JsonInclude.Include.NON_NULL)
open class OasysVersionedEntityResponse(
  open var sanAssessmentId: UUID = UUID(0, 0),
  open var sanAssessmentVersion: Long = 0,
  open var sentencePlanId: UUID = UUID(0, 0),
  open var sentencePlanVersion: Long = 0,
)
