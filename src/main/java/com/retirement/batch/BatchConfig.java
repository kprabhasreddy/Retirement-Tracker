package com.retirement.batch;

import com.retirement.model.Employee;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.item.file.mapping.BeanWrapperFieldSetMapper;
import org.springframework.batch.item.file.transform.DelimitedLineTokenizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.transaction.PlatformTransactionManager;

import java.beans.PropertyEditorSupport;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * Spring Batch configuration for employee CSV import.
 */
@Configuration
@RequiredArgsConstructor
@Slf4j
public class BatchConfig {

    private final EmployeeItemProcessor employeeItemProcessor;
    private final EmployeeItemWriter employeeItemWriter;

    /**
     * Creates a FlatFileItemReader for the given CSV resource.
     */
    public FlatFileItemReader<EmployeeCsvRecord> createEmployeeCsvReader(Resource csvResource) {
        BeanWrapperFieldSetMapper<EmployeeCsvRecord> fieldSetMapper = new BeanWrapperFieldSetMapper<>();
        fieldSetMapper.setTargetType(EmployeeCsvRecord.class);

        // Custom property editors for date and decimal conversion
        Map<Class<?>, PropertyEditorSupport> customEditors = new HashMap<>();
        customEditors.put(LocalDate.class, new LocalDatePropertyEditor());
        customEditors.put(BigDecimal.class, new BigDecimalPropertyEditor());
        fieldSetMapper.setCustomEditors(customEditors);

        return new FlatFileItemReaderBuilder<EmployeeCsvRecord>()
                .name("employeeCsvReader")
                .resource(csvResource)
                .linesToSkip(1) // Skip header row
                .delimited()
                .delimiter(",")
                .names("username", "password", "email", "firstName", "lastName",
                        "salary", "hireDate", "dateOfBirth")
                .fieldSetMapper(fieldSetMapper)
                .build();
    }

    /**
     * Creates the employee import step.
     */
    @Bean
    public Step employeeImportStep(JobRepository jobRepository,
                                   PlatformTransactionManager transactionManager) {
        return new StepBuilder("employeeImportStep", jobRepository)
                .<EmployeeCsvRecord, Employee>chunk(10, transactionManager)
                .reader(createEmployeeCsvReader(null)) // Reader is set dynamically
                .processor(employeeItemProcessor)
                .writer(employeeItemWriter)
                .faultTolerant()
                .skipLimit(100)
                .skip(Exception.class)
                .build();
    }

    /**
     * Creates the employee import job.
     */
    @Bean
    public Job employeeImportJob(JobRepository jobRepository, Step employeeImportStep) {
        return new JobBuilder("employeeImportJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(employeeImportStep)
                .build();
    }

    /**
     * Property editor for LocalDate conversion from CSV.
     */
    private static class LocalDatePropertyEditor extends PropertyEditorSupport {
        private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        @Override
        public void setAsText(String text) throws IllegalArgumentException {
            if (text == null || text.isBlank()) {
                setValue(null);
            } else {
                setValue(LocalDate.parse(text.trim(), FORMATTER));
            }
        }
    }

    /**
     * Property editor for BigDecimal conversion from CSV.
     */
    private static class BigDecimalPropertyEditor extends PropertyEditorSupport {
        @Override
        public void setAsText(String text) throws IllegalArgumentException {
            if (text == null || text.isBlank()) {
                setValue(null);
            } else {
                setValue(new BigDecimal(text.trim().replace(",", "")));
            }
        }
    }
}
