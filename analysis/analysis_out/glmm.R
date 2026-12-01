# Rscript analysis_out/glmm.R   (needs lme4)
library(lme4)
d <- read.csv('analysis_out/long_for_glmm.csv'); d$strategy <- relevel(factor(d$strategy), 'CS1')
d$model <- relevel(factor(d$model), 'GPT-4o')
for (cp in unique(d$corpus)) { x <- d[d$corpus == cp, ]; cat('\n====', cp, '====\n')
  m1 <- glmer(accepted ~ strategy * model + (1 | method), data = x, family = binomial, control = glmerControl(optimizer = 'bobyqa'))
  m0 <- glmer(accepted ~ strategy + model + (1 | method), data = x, family = binomial, control = glmerControl(optimizer = 'bobyqa'))
  print(summary(m1)$coefficients); print(anova(m0, m1)) }
