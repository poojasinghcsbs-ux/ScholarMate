"use client";

import { useRouter } from "next/navigation";
import AdminPage from "../../../components/AdminPage";
import ScholarshipForm from "../../../components/ScholarshipForm";

export default function NewScholarship() {
  const router = useRouter();
  return (
    <AdminPage
      active="Manage Scholarships"
      title="Add a scholarship"
      intro="Check every detail against the official source before saving: students see it straight away."
    >
      <ScholarshipForm
        initial={null}
        onSaved={(saved) => router.replace(`/admin/scholarships/${saved.id}?created=1`)}
      />
    </AdminPage>
  );
}
