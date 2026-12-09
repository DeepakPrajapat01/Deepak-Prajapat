import type { CreateInquiryRequest, PublicInquiryResponse } from "@/types";
import { apiRequest } from "./http-client";

export async function submitPublicInquiry(
  payload: CreateInquiryRequest,
): Promise<PublicInquiryResponse> {
  return apiRequest<PublicInquiryResponse>("/public/inquiries", {
    method: "POST",
    body: payload,
  });
}
