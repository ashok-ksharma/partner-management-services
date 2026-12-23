--- This is required by Spring Batch framework (batch_job_instance_seq: name used from Spring Batch 6)

create sequence pms.batch_step_execution_seq maxvalue 9223372036854775807 no cycle;
create sequence pms.batch_job_execution_seq maxvalue 9223372036854775807 no cycle;
create sequence pms.batch_job_instance_seq maxvalue 9223372036854775807 no cycle;